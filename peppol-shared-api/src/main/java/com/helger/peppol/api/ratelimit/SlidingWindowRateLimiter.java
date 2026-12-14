/*
 * Copyright (C) 2014-2026 Philip Helger (www.helger.com)
 * philip[at]helger[dot]com
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.helger.peppol.api.ratelimit;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.Nonnegative;
import com.helger.annotation.concurrent.Immutable;
import com.helger.annotation.concurrent.ThreadSafe;
import com.helger.annotation.style.VisibleForTesting;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.state.EChange;
import com.helger.base.tostring.ToStringGenerator;
import com.helger.base.wrapper.Wrapper;

/**
 * An in-memory, key based rate limiter that allows at most a certain number of requests per key in
 * any sliding time window.<br>
 * It uses the "sliding window counter" approximation: per key only the number of requests in the
 * current and in the previous fixed window are stored, and the previous window is weighted by the
 * part of it that still overlaps with the sliding window. This needs constant memory per key and
 * avoids the bursts of twice the limit that a plain fixed window allows at the window borders.<br>
 * Requests that are over the limit are not counted, so rejected clients regain their budget as
 * time passes, no matter how often they retry.<br>
 * Keys that had no request for two full windows are removed lazily, at most once per window.
 *
 * @author Philip Helger
 * @since 0.11.5
 */
@ThreadSafe
public class SlidingWindowRateLimiter implements IRateLimiter
{
  /**
   * The state of a single key. Instances are immutable, so that a concurrent cleanup can only
   * remove the exact instance it checked.
   */
  @Immutable
  private static final class WindowState
  {
    // The index of the fixed window the counts belong to (time in milliseconds divided by the
    // window duration)
    private final long m_nWindowIndex;
    // Number of accepted requests in the fixed window before m_nWindowIndex
    private final long m_nPreviousCount;
    // Number of accepted requests in the fixed window m_nWindowIndex
    private final long m_nCurrentCount;

    WindowState (final long nWindowIndex, final long nPreviousCount, final long nCurrentCount)
    {
      m_nWindowIndex = nWindowIndex;
      m_nPreviousCount = nPreviousCount;
      m_nCurrentCount = nCurrentCount;
    }

    /**
     * @param nWindowIndex
     *        The index of the current window.
     * @return The state moved to the provided window index. Never <code>null</code>.
     */
    @NonNull
    WindowState getMovedTo (final long nWindowIndex)
    {
      // Still the same fixed window - nothing to move
      if (nWindowIndex == m_nWindowIndex)
        return this;

      // The directly following window: the current count becomes the previous one and the new
      // window starts empty
      if (nWindowIndex == m_nWindowIndex + 1)
        return new WindowState (nWindowIndex, m_nCurrentCount, 0);

      // At least one full window without requests in between: the stored current window is now
      // two or more windows old and no longer overlaps the sliding window, so both counts are 0
      return new WindowState (nWindowIndex, 0, 0);
    }

    boolean isStale (final long nWindowIndex)
    {
      // Moving this state to the provided window would result in two zero counts (see getMovedTo),
      // so removing it from the map makes no difference to the result
      return nWindowIndex - m_nWindowIndex >= 2;
    }
  }

  private final Duration m_aWindow;
  // The window duration in milliseconds, so that it does not need to be converted per request
  private final long m_nWindowMillis;
  private final long m_nMaxRequests;
  // The clock - only differences between values matter, not the absolute value
  private final LongSupplier m_aMillisSupplier;
  // Key to state. A concurrent map so that different keys never block each other
  private final Map <String, WindowState> m_aMap = new ConcurrentHashMap <> ();
  // The window index in which the last cleanup of stale keys ran
  private final AtomicLong m_aLastCleanupWindowIndex;

  /**
   * Constructor
   *
   * @param aWindow
   *        The duration of the sliding window. Must be at least 1 millisecond.
   * @param nMaxRequests
   *        The maximum number of requests per key within any sliding window. Must be &gt; 0.
   */
  public SlidingWindowRateLimiter (@NonNull final Duration aWindow, @Nonnegative final long nMaxRequests)
  {
    // Use a monotonic clock, so that changes to the system time have no effect
    this (aWindow, nMaxRequests, () -> System.nanoTime () / 1_000_000L);
  }

  @VisibleForTesting
  SlidingWindowRateLimiter (@NonNull final Duration aWindow,
                            @Nonnegative final long nMaxRequests,
                            @NonNull final LongSupplier aMillisSupplier)
  {
    ValueEnforcer.notNull (aWindow, "Window");
    ValueEnforcer.isTrue (aWindow.toMillis () > 0, "Window must be at least 1 millisecond");
    ValueEnforcer.isGT0 (nMaxRequests, "MaxRequests");
    ValueEnforcer.notNull (aMillisSupplier, "MillisSupplier");
    m_aWindow = aWindow;
    m_nWindowMillis = aWindow.toMillis ();
    m_nMaxRequests = nMaxRequests;
    m_aMillisSupplier = aMillisSupplier;
    // Pretend a cleanup just happened, so the first one runs in the next window. Before that there
    // can be no stale keys anyway.
    m_aLastCleanupWindowIndex = new AtomicLong (Math.floorDiv (aMillisSupplier.getAsLong (), m_nWindowMillis));
  }

  private void _cleanupIfNeeded (final long nWindowIndex)
  {
    // Run the cleanup at most once per window. That bounds the memory to the keys used in the last
    // two windows (plus the keys of the window before, until the next cleanup), and keeps the cost
    // of iterating the whole map away from most requests.
    final long nLastCleanup = m_aLastCleanupWindowIndex.get ();

    // The compareAndSet makes sure, that only one of several concurrent threads that see a new
    // window performs the cleanup - the others continue without waiting
    if (nWindowIndex > nLastCleanup && m_aLastCleanupWindowIndex.compareAndSet (nLastCleanup, nWindowIndex))
    {
      // ConcurrentHashMap only removes an entry if it still maps to the exact instance the
      // predicate checked. As WindowState is immutable, every update creates a new instance, so a
      // key that was updated concurrently is kept and no count is lost.
      m_aMap.values ().removeIf (x -> x.isStale (nWindowIndex));
    }
  }

  /**
   * @return The duration of the sliding window as provided in the constructor. Never
   *         <code>null</code>.
   */
  @NonNull
  public final Duration getWindow ()
  {
    return m_aWindow;
  }

  /**
   * @return The maximum number of requests per key within the sliding window. Always &gt; 0.
   */
  @Nonnegative
  public final long getMaxRequests ()
  {
    return m_nMaxRequests;
  }

  /**
   * @return The number of keys currently tracked. Stale keys are only removed periodically, so
   *         this may contain keys whose budget is already fully restored. Always &ge; 0.
   */
  @Nonnegative
  public final int getKeyCount ()
  {
    return m_aMap.size ();
  }

  public boolean isOverLimitWhenIncremented (@NonNull final String sKey)
  {
    ValueEnforcer.notNull (sKey, "Key");

    final long nNow = m_aMillisSupplier.getAsLong ();

    // Split the time line into fixed windows of the configured duration. floorDiv and floorMod are
    // used instead of "/" and "%" because System.nanoTime may be negative, and the windows must
    // still be contiguous and the elapsed time never negative.
    final long nWindowIndex = Math.floorDiv (nNow, m_nWindowMillis);
    final long nElapsedInWindow = Math.floorMod (nNow, m_nWindowMillis);

    // The sliding window ends now and starts one window duration ago. It covers the elapsed part of
    // the current fixed window plus the remaining part of the previous fixed window. This is the
    // share of the previous window that still overlaps with the sliding window: 1.0 at the start of
    // the current window, going down to almost 0.0 at its end.
    final double dPreviousWeight = (m_nWindowMillis - nElapsedInWindow) / (double) m_nWindowMillis;

    final Wrapper <Boolean> aOverLimit = new Wrapper <> (Boolean.FALSE);

    // compute runs atomically per key, so concurrent requests for the same key are counted one after
    // the other and can never exceed the limit together
    m_aMap.compute (sKey, (k, aOld) -> {
      // Get the state for the current window - a new key starts with empty counts
      final WindowState aState = aOld == null ? new WindowState (nWindowIndex, 0, 0) : aOld.getMovedTo (nWindowIndex);

      // Estimate the number of requests in the sliding window, assuming that the requests of the
      // previous window were evenly spread over it
      final double dEstimated = aState.m_nPreviousCount * dPreviousWeight + aState.m_nCurrentCount;

      // Check if this request would exceed the limit
      if (dEstimated + 1 > m_nMaxRequests)
      {
        // Over the limit - don't count the request. Otherwise a client that keeps retrying would
        // never get below the limit again. The moved state is still stored, so that the move does
        // not need to be repeated.
        aOverLimit.set (Boolean.TRUE);
        return aState;
      }

      // Within the limit - count the request in the current window. A new instance is required,
      // as the cleanup relies on the instance changing with every update.
      return new WindowState (nWindowIndex, aState.m_nPreviousCount, aState.m_nCurrentCount + 1);
    });

    // Opportunistically remove stale keys - done outside of compute, as a ConcurrentHashMap must
    // not be modified from within a compute function
    _cleanupIfNeeded (nWindowIndex);

    return aOverLimit.get ().booleanValue ();
  }

  @NonNull
  public EChange resetLimit (@NonNull final String sKey)
  {
    ValueEnforcer.notNull (sKey, "Key");
    return EChange.valueOf (m_aMap.remove (sKey) != null);
  }

  @Override
  public String toString ()
  {
    return new ToStringGenerator (null).append ("Window", m_aWindow)
                                       .append ("MaxRequests", m_nMaxRequests)
                                       .append ("KeyCount", m_aMap.size ())
                                       .getToString ();
  }
}
