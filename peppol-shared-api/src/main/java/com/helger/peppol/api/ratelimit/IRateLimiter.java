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

import org.jspecify.annotations.NonNull;

import com.helger.base.state.EChange;

/**
 * Base interface for a key based rate limiter. Each key (e.g. a client IP address) has its own
 * budget.
 *
 * @author Philip Helger
 * @since 0.11.5
 */
public interface IRateLimiter
{
  /**
   * Try to count one request for the provided key. If the limit is not yet reached, the request is
   * counted and <code>false</code> is returned. If the limit would be exceeded by this request, the
   * request is not counted and <code>true</code> is returned.
   *
   * @param sKey
   *        The key to count the request for. May not be <code>null</code>.
   * @return <code>true</code> if the request is over the limit and should be rejected,
   *         <code>false</code> if the request is within the limit.
   */
  boolean isOverLimitWhenIncremented (@NonNull String sKey);

  /**
   * Forget everything that was counted for the provided key.
   *
   * @param sKey
   *        The key to reset. May not be <code>null</code>.
   * @return {@link EChange#CHANGED} if the key was known, {@link EChange#UNCHANGED} otherwise.
   */
  @NonNull
  EChange resetLimit (@NonNull String sKey);
}
