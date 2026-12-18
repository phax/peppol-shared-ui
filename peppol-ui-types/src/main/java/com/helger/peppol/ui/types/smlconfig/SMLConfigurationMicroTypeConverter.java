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
package com.helger.peppol.ui.types.smlconfig;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.Immutable;
import com.helger.annotation.misc.ContainsSoftMigration;
import com.helger.edelivery.smp.ESMPAPIType;
import com.helger.peppol.sml.SMLInfo;
import com.helger.peppolid.factory.ESMPIdentifierType;
import com.helger.xml.microdom.IMicroElement;
import com.helger.xml.microdom.IMicroQName;
import com.helger.xml.microdom.MicroElement;
import com.helger.xml.microdom.MicroQName;
import com.helger.xml.microdom.convert.IMicroTypeConverter;
import com.helger.xml.microdom.convert.MicroTypeConverter;

@Immutable
public final class SMLConfigurationMicroTypeConverter implements IMicroTypeConverter <SMLConfiguration>
{
  private static final String ELEMENT_SML_INFO = "smlinfo";
  private static final IMicroQName ATTR_SMP_API_TYPE = new MicroQName ("smpapitype");
  private static final IMicroQName ATTR_SMP_IDENTIFIER_TYPE = new MicroQName ("smpidtype");
  private static final IMicroQName ATTR_PRODUCTION = new MicroQName ("prod");
  private static final IMicroQName ATTR_PRIORITY = new MicroQName ("priority");

  @NonNull
  public IMicroElement convertToMicroElement (@NonNull final SMLConfiguration aObj,
                                              @Nullable final String sNamespaceURI,
                                              @NonNull final String sTagName)
  {
    final IMicroElement aElement = new MicroElement (sNamespaceURI, sTagName);
    aElement.addChild (MicroTypeConverter.convertToMicroElement (aObj.getSMLInfo (), sNamespaceURI, ELEMENT_SML_INFO));
    aElement.setAttribute (ATTR_SMP_API_TYPE, aObj.getSMPAPIType ().getID ());
    aElement.setAttribute (ATTR_SMP_IDENTIFIER_TYPE, aObj.getSMPIdentifierType ().getID ());
    aElement.setAttribute (ATTR_PRODUCTION, aObj.isProduction ());
    aElement.setAttribute (ATTR_PRIORITY, aObj.getPriority ());
    return aElement;
  }

  @NonNull
  @ContainsSoftMigration
  public SMLConfiguration convertToNative (@NonNull final IMicroElement aElement)
  {
    final IMicroElement eSMLInfo = aElement.getFirstChildElement (ELEMENT_SML_INFO);
    final SMLInfo aSMLInfo;
    final ESMPAPIType eSMPAPIType;
    final ESMPIdentifierType eSMPIdentifierType;
    final boolean bProduction;
    final int nPriority;
    if (eSMLInfo != null)
    {
      aSMLInfo = MicroTypeConverter.convertToNative (eSMLInfo, SMLInfo.class);
      eSMPAPIType = ESMPAPIType.getFromIDOrDefault (aElement.getAttributeValue (ATTR_SMP_API_TYPE), ESMPAPIType.PEPPOL);
      eSMPIdentifierType = ESMPIdentifierType.getFromIDOrDefault (aElement.getAttributeValue (ATTR_SMP_IDENTIFIER_TYPE),
                                                                  ESMPIdentifierType.PEPPOL);
      bProduction = aElement.getAttributeValueAsBool (ATTR_PRODUCTION, false);
      // Default to 0
      nPriority = aElement.getAttributeValueAsInt (ATTR_PRIORITY, ISMLConfiguration.PRIO_DEFAULT);
    }
    else
    {
      // Assume we read legacy data
      aSMLInfo = MicroTypeConverter.convertToNative (aElement, SMLInfo.class);
      eSMPAPIType = ESMPAPIType.PEPPOL;
      eSMPIdentifierType = ESMPIdentifierType.PEPPOL;
      bProduction = false;
      // Default to 0
      nPriority = ISMLConfiguration.PRIO_DEFAULT;
    }
    return new SMLConfiguration (aSMLInfo, eSMPAPIType, eSMPIdentifierType, bProduction, nPriority);
  }
}
