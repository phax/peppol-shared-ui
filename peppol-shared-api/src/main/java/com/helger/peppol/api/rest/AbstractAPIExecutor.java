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
package com.helger.peppol.api.rest;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.log.LogEscapeHelper;
import com.helger.base.timing.StopWatch;
import com.helger.base.trait.IGenericImplTrait;
import com.helger.http.CHttp;
import com.helger.http.CHttpHeader;
import com.helger.httpclient.HttpClientSettings;
import com.helger.json.serialize.JsonWriterSettings;
import com.helger.peppol.api.config.PeppolSharedAPIConfig;
import com.helger.peppol.api.ratelimit.IRateLimiter;
import com.helger.peppol.api.ratelimit.SlidingWindowRateLimiter;
import com.helger.photon.api.IAPIDescriptor;
import com.helger.photon.api.IAPIExecutor;
import com.helger.photon.app.PhotonUnifiedResponse;
import com.helger.servlet.response.UnifiedResponse;
import com.helger.web.scope.IRequestWebScopeWithoutResponse;

@NotThreadSafe ("The rate limit settings are changed without locking")
public abstract class AbstractAPIExecutor <IMPLTYPE extends AbstractAPIExecutor <IMPLTYPE>> implements
                                          IAPIExecutor,
                                          IGenericImplTrait <IMPLTYPE>
{
  public static final int DEFAULT_RETRY_AFTER_SECONDS = 5;
  protected static final AtomicInteger COUNTER = new AtomicInteger (0);

  private static final Logger LOGGER = LoggerFactory.getLogger (AbstractAPIExecutor.class);

  protected final Consumer <? super HttpClientSettings> m_aHCSModifier;
  protected boolean m_bRateLimitEnabled = false;
  protected IRateLimiter m_aRequestRateLimiter = null;

  /**
   * @param sUserAgent
   *        The user agent to be used for outbound HTTP connections.
   */
  protected AbstractAPIExecutor (@NonNull @Nonempty final String sUserAgent)
  {
    ValueEnforcer.notEmpty (sUserAgent, "UserAgent");
    m_aHCSModifier = hcs -> { hcs.setUserAgent (sUserAgent); };
  }

  @NonNull
  public final IMPLTYPE setRateLimitEnabled (final boolean bEnabled)
  {
    if (bEnabled)
    {
      m_bRateLimitEnabled = true;

      final long nDurationSecs = PeppolSharedAPIConfig.getRestAPILimitDurationSeconds ();
      final long nRequestsInDuration = PeppolSharedAPIConfig.getRestAPILimitRequestsInDuration ();
      if (nDurationSecs > 0 && nRequestsInDuration > 0)
      {
        // Limit per key
        m_aRequestRateLimiter = new SlidingWindowRateLimiter (Duration.ofSeconds (nDurationSecs), nRequestsInDuration);
        LOGGER.info ("Installed REST API rate limiter with a maximum of " +
                     nRequestsInDuration +
                     " requests per " +
                     nDurationSecs +
                     " seconds for class " +
                     getClass ().getSimpleName ());
      }
      else
      {
        m_aRequestRateLimiter = null;
        if (LOGGER.isDebugEnabled ())
          LOGGER.debug ("REST API runs without limit (" + nDurationSecs + "/" + nRequestsInDuration + ")");
      }
    }
    else
    {
      m_bRateLimitEnabled = false;
      m_aRequestRateLimiter = null;
    }
    return thisAsT ();
  }

  protected abstract void invokeAPI (@NonNull @Nonempty String sLogPrefix,
                                     @NonNull IAPIDescriptor aAPIDescriptor,
                                     @NonNull @Nonempty String sPath,
                                     @NonNull Map <String, String> aPathVariables,
                                     @NonNull IRequestWebScopeWithoutResponse aRequestScope,
                                     @NonNull PhotonUnifiedResponse aUnifiedResponse) throws Exception;

  public final void invokeAPI (@NonNull final IAPIDescriptor aAPIDescriptor,
                               @NonNull @Nonempty final String sPath,
                               @NonNull final Map <String, String> aPathVariables,
                               @NonNull final IRequestWebScopeWithoutResponse aRequestScope,
                               @NonNull final UnifiedResponse aUnifiedResponse) throws Exception
  {
    final String sLogPrefix = "[API-" + COUNTER.incrementAndGet () + "] ";

    if (m_bRateLimitEnabled)
    {
      final String sRateLimitKey = "ip:" + PeppolAPIHelper.getRemoteIPAddrProxyAware (aRequestScope.getRequest ());
      final boolean bOverRateLimit = m_aRequestRateLimiter != null ? m_aRequestRateLimiter.isOverLimitWhenIncremented (sRateLimitKey)
                                                                   : false;
      if (bOverRateLimit)
      {
        // Too Many Requests
        if (LOGGER.isDebugEnabled ())
          LOGGER.debug (sLogPrefix + "REST search rate limit exceeded for '" + LogEscapeHelper.getEscaped (sRateLimitKey) + "'");

        aUnifiedResponse.setStatus (CHttp.HTTP_TOO_MANY_REQUESTS)
                        .addCustomResponseHeader (CHttpHeader.RETRY_AFTER,
                                                  Integer.toString (DEFAULT_RETRY_AFTER_SECONDS));
        return;
      }
    }

    final StopWatch aSW = StopWatch.createdStarted ();

    final PhotonUnifiedResponse aPUR = (PhotonUnifiedResponse) aUnifiedResponse;

    // Disable all caching by default
    aPUR.disableCaching ();

    // Default JSON result is formatted
    aPUR.setJsonWriterSettings (JsonWriterSettings.DEFAULT_SETTINGS_FORMATTED);

    // Go on
    invokeAPI (sLogPrefix, aAPIDescriptor, sPath, aPathVariables, aRequestScope, aPUR);

    // Measure time and log only above a certain threshold
    aSW.stop ();
    if (aSW.getMillis () > 100)
      LOGGER.info (sLogPrefix +
                   "Successfully finished '" +
                   aAPIDescriptor.getPathDescriptor ().getAsURLString () +
                   "' after " +
                   aSW.getMillis () +
                   " milliseconds");
  }
}
