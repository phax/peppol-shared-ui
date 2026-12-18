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
package com.helger.peppol.validate.ctrl;

import java.util.Locale;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.CommonsHashSet;
import com.helger.collection.commons.ICommonsList;
import com.helger.collection.commons.ICommonsSet;
import com.helger.diver.api.coord.DVRCoordinate;
import com.helger.html.request.IHCRequestField;
import com.helger.peppol.validate.VESRegistry;
import com.helger.phive.api.executorset.IValidationExecutorSet;
import com.helger.phive.peppol.legacy.PeppolValidation3_10_0;
import com.helger.phive.xml.source.IValidationSourceXML;
import com.helger.photon.uicore.html.select.HCExtSelect;
import com.helger.text.compare.ComparatorHelper;
import com.helger.text.compare.NaturalNumericOrderComparator;

@SuppressWarnings ("deprecation")
@NotThreadSafe
public final class HCVESSelect extends HCExtSelect
{
  // Explicit exclude certain artefacts (because the same artefacts are
  // registered with a different name - e.g. "order" instead of "t01")
  // Later versions only register the "order" version
  private static final ICommonsSet <DVRCoordinate> LEGACY_IDS = new CommonsHashSet <> (PeppolValidation3_10_0.VID_OPENPEPPOL_T01_V3,
                                                                                       PeppolValidation3_10_0.VID_OPENPEPPOL_T16_V3,
                                                                                       PeppolValidation3_10_0.VID_OPENPEPPOL_T19_V3,
                                                                                       PeppolValidation3_10_0.VID_OPENPEPPOL_T58_V3,
                                                                                       PeppolValidation3_10_0.VID_OPENPEPPOL_T71_V3,
                                                                                       PeppolValidation3_10_0.VID_OPENPEPPOL_T76_V3,
                                                                                       PeppolValidation3_10_0.VID_OPENPEPPOL_T77_V3,
                                                                                       PeppolValidation3_10_0.VID_OPENPEPPOL_T110_V3,
                                                                                       PeppolValidation3_10_0.VID_OPENPEPPOL_T111_V3);

  @NonNull
  @Nonempty
  @ReturnsMutableCopy
  public static ICommonsList <IValidationExecutorSet <IValidationSourceXML>> getAllSortedCorrect (@NonNull final Locale aDisplayLocale)
  {
    final ICommonsList <IValidationExecutorSet <IValidationSourceXML>> aAll = new CommonsArrayList <> ();
    for (final IValidationExecutorSet <IValidationSourceXML> aEntry : VESRegistry.getAll ())
      if (!LEGACY_IDS.contains (aEntry.getID ()))
        aAll.add (aEntry);

    final NaturalNumericOrderComparator aCS = new NaturalNumericOrderComparator (ComparatorHelper.getComparatorCollating (aDisplayLocale));
    return aAll.getSortedInline ((x, y) -> {
      if (false)
        return x.getID ().compareTo (y.getID ());
      return aCS.compare (x.getDisplayName (), y.getDisplayName ());
    });
  }

  public HCVESSelect (@NonNull final IHCRequestField aRF, @NonNull final Locale aDisplayLocale)
  {
    super (aRF);

    for (final IValidationExecutorSet <IValidationSourceXML> aEntry : getAllSortedCorrect (aDisplayLocale))
      addOption (aEntry.getID ().getAsSingleID (),
                 aEntry.getDisplayName () + (aEntry.getStatus ().isDeprecated () ? " (deprecated!)" : ""));
    addOptionPleaseSelect (aDisplayLocale);
  }
}
