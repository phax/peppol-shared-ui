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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.Test;

import com.helger.base.state.EChange;

/**
 * Test class for class {@link SlidingWindowRateLimiter}.
 *
 * @author Philip Helger
 */
public final class SlidingWindowRateLimiterTest
{
  private static final String KEY = "ip:1.2.3.4";

  private static int _countAllowed (final SlidingWindowRateLimiter aRL, final String sKey, final int nAttempts)
  {
    int ret = 0;
    for (int i = 0; i < nAttempts; ++i)
      if (!aRL.isOverLimitWhenIncremented (sKey))
        ret++;
    return ret;
  }

  @Test
  public void testLimitWithinWindow ()
  {
    final AtomicLong aNow = new AtomicLong (0);
    final SlidingWindowRateLimiter aRL = new SlidingWindowRateLimiter (Duration.ofSeconds (10), 5, aNow::get);
    assertEquals (5, _countAllowed (aRL, KEY, 5));
    assertTrue (aRL.isOverLimitWhenIncremented (KEY));

    // Still in the same window
    aNow.set (9_999);
    assertTrue (aRL.isOverLimitWhenIncremented (KEY));

    // Other keys are independent
    assertEquals (5, _countAllowed (aRL, "ip:5.6.7.8", 10));
    assertEquals (2, aRL.getKeyCount ());
  }

  @Test
  public void testSlidingWindow ()
  {
    final AtomicLong aNow = new AtomicLong (0);
    final SlidingWindowRateLimiter aRL = new SlidingWindowRateLimiter (Duration.ofSeconds (10), 10, aNow::get);
    assertEquals (10, _countAllowed (aRL, KEY, 10));

    // Directly after the window border the previous window still counts fully - no burst
    aNow.set (10_000);
    assertEquals (0, _countAllowed (aRL, KEY, 10));

    // Half way through the next window, half of the previous window still counts
    aNow.set (15_000);
    assertEquals (5, _countAllowed (aRL, KEY, 10));

    // Two windows later, everything is forgotten
    aNow.set (30_000);
    assertEquals (10, _countAllowed (aRL, KEY, 20));
  }

  @Test
  public void testRejectedRequestsAreNotCounted ()
  {
    final AtomicLong aNow = new AtomicLong (0);
    final SlidingWindowRateLimiter aRL = new SlidingWindowRateLimiter (Duration.ofSeconds (2), 3, aNow::get);
    assertEquals (3, _countAllowed (aRL, KEY, 1_000));

    // Half way through the next window, the previous window counts 1.5 - so 1 more request is
    // allowed. If the 997 rejected requests were counted, nothing would be allowed.
    aNow.set (3_000);
    assertEquals (1, _countAllowed (aRL, KEY, 10));
  }

  @Test
  public void testCleanupOfStaleKeys ()
  {
    final AtomicLong aNow = new AtomicLong (0);
    final SlidingWindowRateLimiter aRL = new SlidingWindowRateLimiter (Duration.ofSeconds (1), 2, aNow::get);
    for (int i = 0; i < 100; ++i)
      assertFalse (aRL.isOverLimitWhenIncremented ("ip:" + i));
    assertEquals (100, aRL.getKeyCount ());

    // The next window: keys are not yet stale
    aNow.set (1_000);
    assertFalse (aRL.isOverLimitWhenIncremented (KEY));
    assertEquals (101, aRL.getKeyCount ());

    // Two windows after their last request the old keys are removed
    aNow.set (2_000);
    assertFalse (aRL.isOverLimitWhenIncremented (KEY));
    assertEquals (1, aRL.getKeyCount ());
  }

  @Test
  public void testResetLimit ()
  {
    final AtomicLong aNow = new AtomicLong (0);
    final SlidingWindowRateLimiter aRL = new SlidingWindowRateLimiter (Duration.ofMinutes (1), 1, aNow::get);
    assertFalse (aRL.isOverLimitWhenIncremented (KEY));
    assertTrue (aRL.isOverLimitWhenIncremented (KEY));
    assertEquals (EChange.CHANGED, aRL.resetLimit (KEY));
    assertEquals (EChange.UNCHANGED, aRL.resetLimit (KEY));
    assertFalse (aRL.isOverLimitWhenIncremented (KEY));
  }

  @Test
  public void testNegativeClock ()
  {
    // System.nanoTime may be negative
    final AtomicLong aNow = new AtomicLong (-5_500);
    final SlidingWindowRateLimiter aRL = new SlidingWindowRateLimiter (Duration.ofSeconds (2), 2, aNow::get);
    assertEquals (2, _countAllowed (aRL, KEY, 5));
    aNow.set (-4_100);
    assertEquals (0, _countAllowed (aRL, KEY, 5));
    aNow.set (-1_000);
    assertEquals (2, _countAllowed (aRL, KEY, 5));
  }

  @Test
  public void testConcurrentAccess () throws InterruptedException
  {
    final AtomicLong aNow = new AtomicLong (0);
    final SlidingWindowRateLimiter aRL = new SlidingWindowRateLimiter (Duration.ofHours (1), 100, aNow::get);
    final AtomicInteger aAllowed = new AtomicInteger (0);
    final ExecutorService aES = Executors.newFixedThreadPool (8);
    for (int i = 0; i < 1_000; ++i)
      aES.submit ( () -> {
        if (!aRL.isOverLimitWhenIncremented (KEY))
          aAllowed.incrementAndGet ();
      });
    aES.shutdown ();
    assertTrue (aES.awaitTermination (1, TimeUnit.MINUTES));
    assertEquals (100, aAllowed.get ());
  }

  @Test
  public void testDefaultClock ()
  {
    final SlidingWindowRateLimiter aRL = new SlidingWindowRateLimiter (Duration.ofMinutes (1), 2);
    assertEquals (Duration.ofMinutes (1), aRL.getWindow ());
    assertEquals (2, aRL.getMaxRequests ());
    assertEquals (2, _countAllowed (aRL, KEY, 5));
  }

  @Test
  public void testInvalidParameters ()
  {
    try
    {
      new SlidingWindowRateLimiter (Duration.ZERO, 1);
      fail ();
    }
    catch (final IllegalArgumentException ex)
    {
      // expected
    }
    try
    {
      new SlidingWindowRateLimiter (Duration.ofSeconds (1), 0);
      fail ();
    }
    catch (final IllegalArgumentException ex)
    {
      // expected
    }
  }
}
