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
package com.helger.peppol.sharedui.page.pub;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.security.cert.X509Certificate;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Element;
import org.xbill.DNS.AAAARecord;
import org.xbill.DNS.ARecord;
import org.xbill.DNS.Lookup;
import org.xbill.DNS.Record;
import org.xbill.DNS.TextParseException;
import org.xbill.DNS.Type;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.base.email.EmailAddressHelper;
import com.helger.base.id.factory.GlobalIDFactory;
import com.helger.base.log.LogEscapeHelper;
import com.helger.base.numeric.mutable.MutableInt;
import com.helger.base.state.ETriState;
import com.helger.base.string.StringCount;
import com.helger.base.string.StringHelper;
import com.helger.base.string.StringImplode;
import com.helger.base.timing.StopWatch;
import com.helger.base.url.URLHelper;
import com.helger.base.wrapper.Wrapper;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.CommonsLinkedHashMap;
import com.helger.collection.commons.CommonsTreeMap;
import com.helger.collection.commons.ICommonsList;
import com.helger.collection.commons.ICommonsOrderedMap;
import com.helger.collection.commons.ICommonsSortedMap;
import com.helger.datetime.format.PDTToString;
import com.helger.datetime.helper.PDTFactory;
import com.helger.datetime.xml.XMLOffsetDateTime;
import com.helger.dns.ip.IPV4Addr;
import com.helger.edelivery.smp.ESMPAPIType;
import com.helger.edelivery.smp.ESMPTransportProfileState;
import com.helger.html.hc.IHCNode;
import com.helger.html.hc.ext.HCA_MailTo;
import com.helger.html.hc.ext.HCExtHelper;
import com.helger.html.hc.html.HC_Target;
import com.helger.html.hc.html.forms.EHCFormMethod;
import com.helger.html.hc.html.forms.HCCheckBox;
import com.helger.html.hc.html.forms.HCEdit;
import com.helger.html.hc.html.grouping.HCDiv;
import com.helger.html.hc.html.grouping.HCHR;
import com.helger.html.hc.html.grouping.HCLI;
import com.helger.html.hc.html.grouping.HCOL;
import com.helger.html.hc.html.grouping.HCUL;
import com.helger.html.hc.html.grouping.IHCLI;
import com.helger.html.hc.html.script.HCScriptInline;
import com.helger.html.hc.html.sections.HCH3;
import com.helger.html.hc.html.sections.HCH4;
import com.helger.html.hc.html.textlevel.HCA;
import com.helger.html.hc.impl.HCNodeList;
import com.helger.html.hc.impl.HCTextNode;
import com.helger.html.jquery.JQuery;
import com.helger.html.jquery.JQueryAjaxBuilder;
import com.helger.html.jquery.JQueryInvocation;
import com.helger.html.js.EJSEvent;
import com.helger.html.jscode.JSAnonymousFunction;
import com.helger.html.jscode.JSAssocArray;
import com.helger.html.jscode.JSExpr;
import com.helger.html.jscode.JSParam;
import com.helger.html.jscode.html.JSHtml;
import com.helger.http.EHttpMethod;
import com.helger.jaxb.GenericJAXBMarshaller;
import com.helger.jaxb.validation.DoNothingValidationEventHandler;
import com.helger.json.IJsonObject;
import com.helger.peppol.api.rest.PeppolAPIHelper;
import com.helger.peppol.businesscard.generic.PDBusinessCard;
import com.helger.peppol.businesscard.generic.PDBusinessEntity;
import com.helger.peppol.businesscard.generic.PDContact;
import com.helger.peppol.businesscard.generic.PDIdentifier;
import com.helger.peppol.businesscard.generic.PDName;
import com.helger.peppol.businesscard.helper.IPDBusinessCardMarshallerCustomizer;
import com.helger.peppol.businesscard.helper.PDBusinessCardHelper;
import com.helger.peppol.security.PeppolTrustStores;
import com.helger.peppol.servicedomain.EPeppolNetwork;
import com.helger.peppol.sharedui.page.AbstractAppWebPage;
import com.helger.peppol.sharedui.page.IWebPageNodeCallback;
import com.helger.peppol.sml.ISMLInfo;
import com.helger.peppol.smp.ESMPTransportProfile;
import com.helger.peppol.ui.CertificateUI;
import com.helger.peppol.ui.feedbackcb.FeedbackCallbackAddToNode;
import com.helger.peppol.ui.nicename.NiceNameUI;
import com.helger.peppol.ui.smlconfig.ui.SMLConfigurationSelect;
import com.helger.peppol.ui.types.PeppolUITypes;
import com.helger.peppol.ui.types.XMLDSig10Helper;
import com.helger.peppol.ui.types.mgr.PhotonPeppolMetaManager;
import com.helger.peppol.ui.types.smlconfig.ISMLConfiguration;
import com.helger.peppol.ui.types.smlconfig.ISMLConfigurationManager;
import com.helger.peppol.ui.types.smp.ISMPClientCreationCallback;
import com.helger.peppol.ui.types.smp.ISMPExtensionsCallback;
import com.helger.peppol.ui.types.smp.SMPQueryParamsUI;
import com.helger.peppolid.CIdentifier;
import com.helger.peppolid.IDocumentTypeIdentifier;
import com.helger.peppolid.IParticipantIdentifier;
import com.helger.peppolid.factory.IIdentifierFactory;
import com.helger.peppolid.factory.SimpleIdentifierFactory;
import com.helger.peppolid.peppol.PeppolIdentifierHelper;
import com.helger.peppolid.peppol.pidscheme.IPeppolParticipantIdentifierScheme;
import com.helger.peppolid.peppol.pidscheme.PeppolParticipantIdentifierSchemeManager;
import com.helger.peppolid.simple.process.SimpleProcessIdentifier;
import com.helger.photon.ajax.decl.AjaxFunctionDeclaration;
import com.helger.photon.audit.AuditHelper;
import com.helger.photon.bootstrap5.CBootstrapCSS;
import com.helger.photon.bootstrap5.alert.BootstrapErrorBox;
import com.helger.photon.bootstrap5.alert.BootstrapWarnBox;
import com.helger.photon.bootstrap5.button.BootstrapButton;
import com.helger.photon.bootstrap5.button.BootstrapLinkButton;
import com.helger.photon.bootstrap5.button.EBootstrapButtonSize;
import com.helger.photon.bootstrap5.button.EBootstrapButtonType;
import com.helger.photon.bootstrap5.buttongroup.BootstrapButtonToolbar;
import com.helger.photon.bootstrap5.card.BootstrapCard;
import com.helger.photon.bootstrap5.form.BootstrapForm;
import com.helger.photon.bootstrap5.form.BootstrapFormGroup;
import com.helger.photon.bootstrap5.grid.BootstrapGridSpec;
import com.helger.photon.bootstrap5.table.BootstrapTable;
import com.helger.photon.bootstrap5.uictrls.ext.BootstrapTechnicalUI;
import com.helger.photon.bootstrap5.utils.BootstrapCollapseHelper;
import com.helger.photon.core.form.FormErrorList;
import com.helger.photon.core.form.RequestField;
import com.helger.photon.core.form.RequestFieldBoolean;
import com.helger.photon.core.interror.InternalErrorBuilder;
import com.helger.photon.uicore.css.CPageParam;
import com.helger.photon.uicore.page.WebPageExecutionContext;
import com.helger.photon.uictrls.famfam.EFamFamFlagIcon;
import com.helger.photon.uictrls.prism.EPrismLanguage;
import com.helger.photon.uictrls.prism.HCPrismJS;
import com.helger.security.certificate.CertificateDecodeHelper;
import com.helger.security.certificate.ECertificateCheckResult;
import com.helger.security.certificate.TrustedCAChecker;
import com.helger.smpclient.bdxr1.BDXRClientReadOnly;
import com.helger.smpclient.bdxr2.BDXR2ClientReadOnly;
import com.helger.smpclient.exception.SMPClientBadResponseException;
import com.helger.smpclient.exception.SMPClientException;
import com.helger.smpclient.httpclient.SMPHttpClientSettings;
import com.helger.smpclient.peppol.SMPClientReadOnly;
import com.helger.smpclient.peppol.utils.W3CEndpointReferenceHelper;
import com.helger.smpclient.redirect.ISMPFollowRedirectCallback;
import com.helger.smpclient.url.dns.PeppolNaptrURLProvider;
import com.helger.text.locale.country.CountryCache;
import com.helger.text.locale.language.LanguageCache;
import com.helger.url.SimpleURL;
import com.helger.url.URLBuilder;
import com.helger.web.scope.IRequestWebScopeWithoutResponse;
import com.helger.xml.serialize.write.XMLWriter;

import jakarta.xml.bind.JAXBException;

@NotThreadSafe
public class PagePublicToolsParticipantInformation extends AbstractAppWebPage
{
  public static final String DEFAULT_ID_SCHEME = PeppolIdentifierHelper.DEFAULT_PARTICIPANT_SCHEME;
  public static final String FIELD_ID_SCHEME = "scheme";
  public static final String FIELD_ID_VALUE = "value";
  public static final String FIELD_SML = "sml";
  public static final String PARAM_QUERY_BUSINESS_CARD = "querybc";
  public static final String PARAM_SHOW_TIME = "showtime";
  public static final String PARAM_XSD_VALIDATION = "xsdvalidation";
  public static final String PARAM_VERIFY_SIGNATURES = "verifysignatures";

  private static final Logger LOGGER = LoggerFactory.getLogger (PagePublicToolsParticipantInformation.class);
  private static final LocalDate PEPPOL_SMP_HTTP_MANDATORY_DATE = PDTFactory.createLocalDate (2026, Month.FEBRUARY, 1);

  // Contains only G3
  private static final TrustedCAChecker PEPPOL_CA_AP_FULL = TrustedCAChecker.builder ()
                                                                            .trustedCACertificates (PeppolTrustStores.Config2025.CERTIFICATE_TEST_AP,
                                                                                                    PeppolTrustStores.Config2025.CERTIFICATE_PRODUCTION_AP)
                                                                            .build ();
  private static final TrustedCAChecker PEPPOL_CA_SMP_FULL = TrustedCAChecker.builder ()
                                                                             .trustedCACertificates (PeppolTrustStores.Config2025.CERTIFICATE_TEST_SMP,
                                                                                                     PeppolTrustStores.Config2025.CERTIFICATE_PRODUCTION_SMP)
                                                                             .build ();

  private final String m_sUserAgent;
  private IWebPageNodeCallback m_aBeforeFormCallback;
  private IWebPageNodeCallback m_aAfterFormCallback;

  @NonNull
  public static String getSchemeHelpText (@Nullable final String sPIValue)
  {
    if (StringHelper.isNotEmpty (sPIValue))
      if (LOGGER.isDebugEnabled ())
        LOGGER.debug ("Getting PI scheme details from '" + LogEscapeHelper.getEscaped (sPIValue) + "'");

    if (StringHelper.getLength (sPIValue) < 4)
      return "";

    final String sScheme = sPIValue.substring (0, 4);
    final IPeppolParticipantIdentifierScheme aScheme = PeppolParticipantIdentifierSchemeManager.getSchemeOfISO6523Code (sScheme);
    if (aScheme == null)
      return "Unknown scheme (" + sScheme + ")";

    String sCountry = aScheme.getCountryCode ();
    final Locale aCountryLocale = CountryCache.getInstance ().getCountry (sCountry);
    if (aCountryLocale != null)
      sCountry = aCountryLocale.getDisplayName (PeppolUITypes.LOCALE_EN) + " (" + sCountry + ")";
    return sCountry + " - " + aScheme.getSchemeName ();
  }

  private static final AjaxFunctionDeclaration AJAX_FIND_PI_SCHEME = addAjax ((aRequestScope, aAjaxResponse) -> {
    final String sPIValue = aRequestScope.params ().getAsString (FIELD_ID_VALUE);
    final String ret = getSchemeHelpText (sPIValue);
    aAjaxResponse.text (ret).disableCaching ();
  });

  public PagePublicToolsParticipantInformation (@NonNull @Nonempty final String sID,
                                                @NonNull @Nonempty final String sUserAgent)
  {
    this (sID, "Participant Information", sUserAgent);
  }

  public PagePublicToolsParticipantInformation (@NonNull @Nonempty final String sID,
                                                @NonNull @Nonempty final String sName,
                                                @NonNull @Nonempty final String sUserAgent)
  {
    super (sID, sName);
    m_sUserAgent = sUserAgent;
  }

  /**
   * @return The callback providing the node to be added directly before the
   *         input form. May be <code>null</code>.
   * @since 0.12.2
   */
  @Nullable
  public final IWebPageNodeCallback getBeforeFormCallback ()
  {
    return m_aBeforeFormCallback;
  }

  /**
   * Set the callback providing the node to be added directly before the input
   * form, e.g. for custom advertisement.
   *
   * @param aBeforeFormCallback
   *        The callback to use. May be <code>null</code>.
   * @return this for chaining
   * @since 0.12.2
   */
  @NonNull
  public final PagePublicToolsParticipantInformation setBeforeFormCallback (@Nullable final IWebPageNodeCallback aBeforeFormCallback)
  {
    m_aBeforeFormCallback = aBeforeFormCallback;
    return this;
  }

  /**
   * @return The callback providing the node to be added directly after the
   *         input form. May be <code>null</code>.
   * @since 0.12.2
   */
  @Nullable
  public final IWebPageNodeCallback getAfterFormCallback ()
  {
    return m_aAfterFormCallback;
  }

  /**
   * Set the callback providing the node to be added directly after the input
   * form, e.g. for custom advertisement.
   *
   * @param aAfterFormCallback
   *        The callback to use. May be <code>null</code>.
   * @return this for chaining
   * @since 0.12.2
   */
  @NonNull
  public final PagePublicToolsParticipantInformation setAfterFormCallback (@Nullable final IWebPageNodeCallback aAfterFormCallback)
  {
    m_aAfterFormCallback = aAfterFormCallback;
    return this;
  }

  @Nullable
  public String getHeaderText (@NonNull final WebPageExecutionContext aWPEC)
  {
    final StringBuilder ret = new StringBuilder ().append (super.getHeaderText (aWPEC));
    if (aWPEC.hasAction (CPageParam.ACTION_PERFORM))
    {
      ret.append (" [")
         .append (aWPEC.params ().getAsString (FIELD_ID_SCHEME, "").trim ())
         .append ("::")
         .append (aWPEC.params ().getAsString (FIELD_ID_VALUE, "").trim ())
         .append (']');
    }
    return ret.toString ();
  }

  @NonNull
  private static BootstrapLinkButton _createOpenInBrowser (@NonNull final String sURL, @NonNull final String sLabel)
  {
    return new BootstrapLinkButton (EBootstrapButtonSize.SMALL).setButtonType (EBootstrapButtonType.OUTLINE_INFO)
                                                               .setHref (new SimpleURL (sURL))
                                                               .addChild (sLabel)
                                                               .setTargetBlank ();
  }

  @NonNull
  private static BootstrapLinkButton _createOpenInBrowser (@NonNull final String sURL)
  {
    return _createOpenInBrowser (sURL, "Open in browser");
  }

  @NonNull
  private IHCNode _createTimingNode (final long nMillis)
  {
    return badgeInfo ("took " + nMillis + " milliseconds");
  }

  /**
   * Create a "danger" badge, in case the provided value read from the SMP contains leading and/or
   * trailing whitespace characters.
   *
   * @param sValueName
   *        The name of the value, to be used in the badge text.
   * @param aValue
   *        The values as read+. May be <code>null</code>.
   * @return <code>null</code> if the value has neither leading nor trailing whitespace characters.
   */
  @Nullable
  private IHCNode _createWhitespaceBadge (@NonNull final String sValueName, @Nullable final String @Nullable... aValues)
  {
    for (final String sValue : aValues)
      if (StringHelper.isNotBlank (sValue))
      {
        final boolean bLeading = StringCount.getLeadingWhitespaceCount (sValue) > 0;
        final boolean bTrailing = StringCount.getTrailingWhitespaceCount (sValue) > 0;
        if (bLeading || bTrailing)
        {
          final String sWhat;
          if (bLeading && bTrailing)
            sWhat = "leading and trailing";
          else
            sWhat = bLeading ? "leading" : "trailing";
          final String sText = "The " + sValueName + " contains " + sWhat + " whitespace characters";
          return badgeDanger (sText).addClass (CBootstrapCSS.MS_2);
        }
      }

    return null;
  }

  private void _printSMPEndpointURL (@NonNull final IHCLI <?> aLIEndpoint,
                                     final String sEndpointRef,
                                     final boolean bIsPeppol)
  {
    aLIEndpoint.addChild (div ("Endpoint URL: ").addChild (StringHelper.isEmpty (sEndpointRef) ? em ("none")
                                                                                               : code (sEndpointRef))
                                                .addChild (_createWhitespaceBadge ("endpoint URL", sEndpointRef)));
    if (bIsPeppol)
    {
      if (StringHelper.isEmpty (sEndpointRef))
        aLIEndpoint.addChild (div (badgeDanger ("The endpoint URL is missing")));
      else
      {
        final URL aURL = URLHelper.getAsURL (sEndpointRef);
        if (aURL == null)
          aLIEndpoint.addChild (div (badgeDanger ("The endpoint URL is invalid")));
        else
        {
          if (!"https".equals (aURL.getProtocol ()))
            aLIEndpoint.addChild (div (badgeDanger ("The endpoint URL must use https")));
          final int nPort = aURL.getPort ();
          if (nPort != -1 && nPort != 443)
            aLIEndpoint.addChild (div (badgeDanger ("The port must be 443")));
        }
      }
    }
  }

  private void _printSMPActivationDate (@NonNull final IHCLI <?> aLIEndpoint,
                                        @Nullable final XMLOffsetDateTime aServiceActivationDate,
                                        @NonNull final Locale aDisplayLocale)
  {
    if (aServiceActivationDate != null)
    {
      final LocalDate aNowDate = PDTFactory.getCurrentLocalDate ();
      final LocalDate aValidFrom = aServiceActivationDate.toLocalDate ();
      aLIEndpoint.addChild (div ("Valid from: " + PDTToString.getAsString (aValidFrom, aDisplayLocale)));
      if (aValidFrom.isAfter (aNowDate))
        aLIEndpoint.addChild (error ("This endpoint is not yet valid!"));
    }
  }

  private void _printSMPExpirationDate (@NonNull final IHCLI <?> aLIEndpoint,
                                        @Nullable final XMLOffsetDateTime aServiceExpirationDate,
                                        @NonNull final Locale aDisplayLocale)
  {
    if (aServiceExpirationDate != null)
    {
      final LocalDate aNowDate = PDTFactory.getCurrentLocalDate ();
      final LocalDate aValidTo = PDTFactory.createLocalDate (aServiceExpirationDate);
      aLIEndpoint.addChild (div ("Valid to: " + PDTToString.getAsString (aValidTo, aDisplayLocale)));
      if (aValidTo.isBefore (aNowDate))
        aLIEndpoint.addChild (error ("This endpoint is no longer valid!"));
    }
  }

  private void _printSMPTransportProfile (@NonNull final IHCLI <?> aLIEndpoint,
                                          @Nullable final String sTransportProfile)
  {
    final HCDiv aDiv = div ("Transport profile: ");
    final ESMPTransportProfile eTransportProfile = ESMPTransportProfile.getFromIDOrNull (sTransportProfile);
    if (eTransportProfile != null)
    {
      // Known transport profile
      final ESMPTransportProfileState eState = eTransportProfile.getState ();
      if (eState.isDeleted ())
        aDiv.addChild (badgeDanger ().addChild (eTransportProfile.getName ()))
            .addChild (badgeDanger ("Identifier is removed").addClass (CBootstrapCSS.MS_2));
      else
        if (eState.isDeprecated ())
          aDiv.addChild (badgeWarn ().addChild (eTransportProfile.getName ()))
              .addChild (badgeWarn ("Identifier is deprecated").addClass (CBootstrapCSS.MS_2));
        else
          aDiv.addChild (badgeSuccess ().addChild (eTransportProfile.getName ()));

      aDiv.addChild (small (" (").addChild (code (sTransportProfile)).addChild (")"));
    }
    else
    {
      aDiv.addChild (code (sTransportProfile)).addChild (" ").addChild (badgeWarn ("non-standard"));
    }
    aDiv.addChild (_createWhitespaceBadge ("transport profile", sTransportProfile));
    aLIEndpoint.addChild (aDiv);
  }

  private void _printSMPTecInfo (@NonNull final IHCLI <?> aLIEndpoint, final String sTecInfo, final String sTecContact)
  {
    final HCDiv aDiv = div ("Technical info: ");
    if (StringHelper.isNotEmpty (sTecInfo))
    {
      final boolean bIsEmail = EmailAddressHelper.isValid (sTecInfo);
      aDiv.addChild (bIsEmail ? HCA_MailTo.createLinkedEmail (sTecInfo) : new HCTextNode (sTecInfo));
      aDiv.addChild (_createWhitespaceBadge ("technical information", sTecInfo));
    }
    if (StringHelper.isNotEmpty (sTecContact))
    {
      if (aDiv.getChildCount () > 1)
        aDiv.addChild (" / ");
      final boolean bIsEmail = EmailAddressHelper.isValid (sTecContact);
      aDiv.addChild (bIsEmail ? HCA_MailTo.createLinkedEmail (sTecContact) : new HCTextNode (sTecContact));
      aDiv.addChild (_createWhitespaceBadge ("technical contact", sTecContact));
    }
    if (aDiv.getChildCount () > 1)
      aLIEndpoint.addChild (aDiv);
  }

  @NonNull
  @Nonempty
  private static String _getEntries (final int n)
  {
    return n == 1 ? "1 entry" : n + " entries";
  }

  private HCDiv _createSMLUsed (@NonNull final ISMLInfo aSMLInfo, final boolean bProdSML)
  {
    return div ("SML used: ").addChild (code (aSMLInfo.getDisplayName () + " / " + aSMLInfo.getDNSZone ()))
                             .addChild (" ")
                             .addChild (bProdSML ? badgeSuccess ("production SML") : badgeWarn ("test SML"));
  }

  @NonNull
  private static String _getCleanDNSZone (@NonNull final String sDNSZone)
  {
    return StringHelper.trimEnd (sDNSZone.trim (), '.').toLowerCase (Locale.US);
  }

  /**
   * Show the non-sensitive parts of the status of a phoss SMP.
   *
   * @param aHeaderUL
   *        The list to add the items to. May not be <code>null</code>.
   * @param aStatus
   *        The status JSON as retrieved from the SMP. May not be <code>null</code>.
   * @param aSMLInfo
   *        The SML used for the query. May not be <code>null</code>.
   * @param aTimingNode
   *        The optional timing node to show. May be <code>null</code>.
   */
  private void _addPhossSMPStatus (@NonNull final HCUL aHeaderUL,
                                   @NonNull final IJsonObject aStatus,
                                   @NonNull final ISMLInfo aSMLInfo,
                                   @Nullable final IHCNode aTimingNode)
  {
    final HCDiv aSoftwareDiv = div ("SMP software: ");
    if (!aStatus.getAsBoolean ("status.enabled", true))
    {
      // phoss SMP with disabled status API
      aHeaderUL.addItem (aSoftwareDiv.addChild (code ("phoss SMP"))
                                     .addChild (" ")
                                     .addChild (badgeInfo ("status API is disabled"))
                                     .addChild (" ")
                                     .addChild (aTimingNode));
      return;
    }

    aSoftwareDiv.addChild (code (aStatus.getAsString ("smp.application", "phoss SMP")));
    final String sVersion = aStatus.getAsString ("version.smp");
    if (StringHelper.isNotEmpty (sVersion))
      aSoftwareDiv.addChild (" version ").addChild (code (sVersion));
    if ("test".equals (aStatus.getAsString ("smp.mode")))
      aSoftwareDiv.addChild (" ").addChild (badgeWarn ("runs in test mode"));
    aSoftwareDiv.addChild (" ").addChild (aTimingNode);

    final BootstrapButton aToggle = new BootstrapButton (EBootstrapButtonType.DEFAULT,
                                                         EBootstrapButtonSize.SMALL).addChild ("Toggle phoss SMP Details")
                                                                                    .addClass (CBootstrapCSS.MS_3);
    aSoftwareDiv.addChild (aToggle);
    final HCLI aSoftwareItem = aHeaderUL.addAndReturnItem (aSoftwareDiv);

    final HCUL aDetailsUL = new HCUL ();
    aSoftwareItem.addChild (aDetailsUL);
    BootstrapCollapseHelper.makeCollapsible (aToggle, aDetailsUL);

    final String sSMPID = aStatus.getAsString ("smp.id");
    if (StringHelper.isNotEmpty (sSMPID))
      aDetailsUL.addItem (div ("SMP ID: ").addChild (code (sSMPID)));

    final String sRestType = aStatus.getAsString ("smp.resttype");
    if (StringHelper.isNotEmpty (sRestType))
      aDetailsUL.addItem (div ("REST API type: ").addChild (code (sRestType)));

    final String sIdentifierType = aStatus.getAsString ("smp.identifiertype");
    if (StringHelper.isNotEmpty (sIdentifierType))
      aDetailsUL.addItem (div ("Identifier type: ").addChild (code (sIdentifierType)));

    // SML integration
    {
      final HCDiv aSMLDiv = div ("SML integration: ");
      if (aStatus.getAsBoolean ("smp.sml.enabled", false))
      {
        aSMLDiv.addChild (badgeSuccess ("enabled"));
        final String sSMPDNSZone = aStatus.getAsString ("smp.sml.dnszone");
        if (StringHelper.isNotEmpty (sSMPDNSZone))
        {
          aSMLDiv.addChild (" - DNS zone: ").addChild (code (sSMPDNSZone));
          if (StringHelper.isNotEmpty (aSMLInfo.getDNSZone ()) &&
              !_getCleanDNSZone (sSMPDNSZone).equals (_getCleanDNSZone (aSMLInfo.getDNSZone ())))
            aSMLDiv.addChild (" ").addChild (badgeDanger ("differs from the SML used for this query"));
        }
      }
      else
        aSMLDiv.addChild (badgeWarn ("disabled"));
      aDetailsUL.addItem (aSMLDiv);
    }

    // Peppol Directory integration
    {
      final HCDiv aPDDiv = div ("Peppol Directory integration: ");
      if (aStatus.getAsBoolean ("smp.pd.enabled", false))
      {
        aPDDiv.addChild (badgeSuccess ("enabled"));
        final String sPDHostName = aStatus.getAsString ("smp.pd.hostname");
        if (StringHelper.isNotEmpty (sPDHostName))
          aPDDiv.addChild (" - host: ").addChild (code (sPDHostName));
        aPDDiv.addChild (" - automatic Business Card updates: ")
              .addChild (code (aStatus.getAsBoolean ("smp.pd.auto-update", false) ? "yes" : "no"));
      }
      else
        aPDDiv.addChild (badgeWarn ("disabled"));
      aDetailsUL.addItem (aPDDiv);
    }
  }

  private void _queryParticipant (@NonNull final WebPageExecutionContext aWPEC,
                                  final String sParticipantIDScheme,
                                  final String sParticipantIDValue,
                                  @Nullable final ISMLConfiguration aSelectedSMLConfiguration,
                                  final boolean bSMLAutoDetect,
                                  final boolean bQueryBusinessCard,
                                  final boolean bShowTime,
                                  final boolean bXSDValidation,
                                  final boolean bVerifySignatures)
  {
    final HCNodeList aNodeList = aWPEC.getNodeList ();
    final Locale aDisplayLocale = aWPEC.getDisplayLocale ();
    final IRequestWebScopeWithoutResponse aRequestScope = aWPEC.getRequestScope ();
    final ISMLConfigurationManager aSMLConfigurationMgr = PhotonPeppolMetaManager.getSMLConfigurationMgr ();
    final OffsetDateTime aNowDateTime = PDTFactory.getCurrentOffsetDateTime ();
    final LocalDateTime aNowLocalDateTime = aNowDateTime.toLocalDateTime ();

    final String sParticipantIDUriEncoded = CIdentifier.getURIEncoded (sParticipantIDScheme, sParticipantIDValue);

    LOGGER.info ("Start querying the Participant information of '" + sParticipantIDUriEncoded + "'");

    // Try to print the basic information before an error occurs
    aNodeList.addChild (div ("Querying the following SMP for ").addChild (code (sParticipantIDUriEncoded))
                                                               .addChild (":"));

    final ICommonsList <JAXBException> aSMPExceptions = new CommonsArrayList <> ();

    try
    {
      final HCUL aHeaderUL = new HCUL ();
      aNodeList.addChild (aHeaderUL);

      // Determine the SML if it auto detect is enabled
      // Determine the SMP query parameters
      SMPQueryParamsUI aSMPQueryParams = null;
      {
        ISMLConfiguration aRealSMLConfiguration = aSelectedSMLConfiguration;
        if (bSMLAutoDetect)
        {
          final ICommonsList <ISMLConfiguration> aSortedList = aSMLConfigurationMgr.getAllSorted ();
          if (LOGGER.isDebugEnabled ())
            LOGGER.debug ("Sorted SML Configs: " +
                          StringImplode.imploder ()
                                       .source (aSortedList, ISMLConfiguration::getID)
                                       .separator (", ")
                                       .build ());

          for (final ISMLConfiguration aCurSML : aSortedList)
          {
            aSMPQueryParams = SMPQueryParamsUI.createForSMLOrNull (aCurSML,
                                                                   sParticipantIDScheme,
                                                                   sParticipantIDValue,
                                                                   false);
            if (aSMPQueryParams != null && aSMPQueryParams.isSMPRegisteredInDNS ())
            {
              // Found it
              aRealSMLConfiguration = aCurSML;
              break;
            }
          }

          // Ensure to go into the exception handler
          if (aRealSMLConfiguration == null)
          {
            LOGGER.error ("Failed to autodetect a matching SML for '" + sParticipantIDUriEncoded + "'");

            aNodeList.addChild (error (div ("Seems like the participant ID " +
                                            sParticipantIDUriEncoded +
                                            " is not known in any of the configured networks.")));

            // Audit failure
            AuditHelper.onAuditExecuteFailure ("participant-information", sParticipantIDUriEncoded, "no-sml-found");
            return;
          }

          LOGGER.info ("Participant ID '" +
                       sParticipantIDUriEncoded +
                       "': auto detected SML '" +
                       aRealSMLConfiguration.getID () +
                       "'");
        }
        else
        {
          // SML configuration is not null
          aSMPQueryParams = SMPQueryParamsUI.createForSMLOrNull (aRealSMLConfiguration,
                                                                 sParticipantIDScheme,
                                                                 sParticipantIDValue,
                                                                 true);
        }

        if (aSMPQueryParams == null)
        {
          // Show basic stuff anyway
          if (aRealSMLConfiguration != null)
          {
            aHeaderUL.addItem (_createSMLUsed (aRealSMLConfiguration.getSMLInfo (),
                                               aRealSMLConfiguration.isProduction ()));
            aHeaderUL.addItem (div ("Query API: ").addChild (code (aRealSMLConfiguration.getSMPAPIType ()
                                                                                        .getDisplayName ())));
            switch (aRealSMLConfiguration.getSMPAPIType ())
            {
              default ->
              {
                final var aParticipantID = SimpleIdentifierFactory.INSTANCE.createParticipantIdentifier (sParticipantIDScheme,
                                                                                                         sParticipantIDValue);
                aHeaderUL.addItem (div ("DNS NAPTR domain: ").addChild (code (PeppolNaptrURLProvider.INSTANCE.getDNSNameOfParticipant (aParticipantID,
                                                                                                                                       aRealSMLConfiguration.getSMLInfo ()))));
              }
            }
          }

          // Failed to determine SMP query params
          LOGGER.error ("Participant ID '" +
                        sParticipantIDUriEncoded +
                        "': failed to resolve SMP query parameters for SML '" +
                        aRealSMLConfiguration.getID () +
                        "'");

          aNodeList.addChild (error (div ("Failed to resolve participant ID " +
                                          sParticipantIDUriEncoded +
                                          " for the provided network.")).addChild (bSMLAutoDetect ? null
                                                                                                  : div ("Try selecting a different SML - maybe this helps")));

          // Audit failure
          AuditHelper.onAuditExecuteFailure ("participant-information",
                                             sParticipantIDUriEncoded,
                                             "smp-query-params-null");
          return;
        }
      }

      final IParticipantIdentifier aParticipantID = aSMPQueryParams.getParticipantID ();
      final URL aSMPHost = URLHelper.getAsURL (aSMPQueryParams.getSMPHostURI ());
      final ESMPAPIType eAPIType = aSMPQueryParams.getSMPAPIType ();

      LOGGER.info ("Participant information of '" +
                   sParticipantIDUriEncoded +
                   "' is queried using SMP API '" +
                   eAPIType +
                   "' from '" +
                   aSMPQueryParams.getSMPHostURI () +
                   "' using SML '" +
                   aSMPQueryParams.getSMLInfo ().getID () +
                   "'; XSD validation=" +
                   bXSDValidation +
                   "; verify signatures=" +
                   bVerifySignatures);

      {
        if (LOGGER.isDebugEnabled ())
          LOGGER.debug ("Trying to resolve SMP '" + aSMPHost.getHost () + "' by DNS");

        // Information only
        aHeaderUL.addItem (_createSMLUsed (aSMPQueryParams.getSMLInfo (), aSMPQueryParams.isProductionSML ()));
        aHeaderUL.addItem (div ("Query API: ").addChild (code (eAPIType.getDisplayName ())));

        final String sURL1 = aSMPHost.toExternalForm ();
        IHCNode aResolvedNameSuffix = null;
        switch (eAPIType)
        {
          default -> aHeaderUL.addItem (div ("DNS NAPTR domain: ").addChild (code (PeppolNaptrURLProvider.INSTANCE.getDNSNameOfParticipant (aParticipantID,
                                                                                                                                            aSMPQueryParams.getSMLInfo ()))));
        }

        // Check schema
        switch (eAPIType)
        {
          case PEPPOL:
            if (!sURL1.startsWith ("https://"))
            {
              // Mandatory per 1.2.2026 to use https
              if (aNowLocalDateTime.toLocalDate ().isBefore (PEPPOL_SMP_HTTP_MANDATORY_DATE))
                aResolvedNameSuffix = badgeWarn ("Not yet using https").addClass (CBootstrapCSS.MS_2);
              else
                aResolvedNameSuffix = badgeDanger ("Not yet using https").addClass (CBootstrapCSS.MS_2);
            }
            break;
        }

        aHeaderUL.addItem (div ("Resolved name: ").addChild (code (sURL1)).addChild (aResolvedNameSuffix),
                           div (_createOpenInBrowser (sURL1, "Open in browser [may fail]")));

        final BootstrapButton aNetworkToggle = new BootstrapButton (EBootstrapButtonType.DEFAULT,
                                                                    EBootstrapButtonSize.SMALL).addChild ("Toggle Network Details");
        final HCLI aNetworkItem = aHeaderUL.addAndReturnItem (aNetworkToggle);

        final HCUL aNetworkUL = new HCUL ();
        aNetworkItem.addChild (aNetworkUL);
        BootstrapCollapseHelper.makeCollapsible (aNetworkToggle, aNetworkUL);

        // Explicit query with the dnsjava lookup
        // Hidden feature to show more details
        if (aWPEC.params ().hasStringValue ("dnsjava", "true"))
        {
          final StopWatch aSWDNSLookup = StopWatch.createdStarted ();
          LOGGER.info ("Start DNSJava lookup");
          Record [] aRecords = null;
          try
          {
            // First IPv4 then IPv6
            aRecords = new Lookup (aSMPHost.getHost (), Type.A).run ();
            if (aRecords == null)
              aRecords = new Lookup (aSMPHost.getHost (), Type.AAAA).run ();
          }
          catch (final TextParseException ex)
          {
            // Ignore
          }
          if (aRecords != null)
            for (final Record aRecord : aRecords)
            {
              final boolean bIPV4 = aRecord instanceof ARecord;
              final String sURL2 = aRecord.rdataToString ();
              final String sURL3;
              if (bIPV4)
              {
                final ARecord aARec = (ARecord) aRecord;
                final InetAddress aNice = aARec.getAddress ();
                sURL3 = aNice != null ? aNice.getCanonicalHostName () : null;
              }
              else
              {
                final AAAARecord aARec = (AAAARecord) aRecord;
                final InetAddress aNice = aARec.getAddress ();
                sURL3 = aNice != null ? aNice.getCanonicalHostName () : null;
              }

              final HCDiv aDiv1 = div ("[dnsjava] IP" + (bIPV4 ? "v4" : "v6") + " address: ").addChild (code (sURL2));
              if (sURL3 != null)
                aDiv1.addChild (" - reverse lookup: ").addChild (code (sURL3));
              else
                aDiv1.addChild (" - reverse lookup failed");

              final HCDiv aDiv2 = div (_createOpenInBrowser ("http://" + sURL2,
                                                             "Open IP in browser (http) [may fail]"));
              aDiv2.addChild (" ")
                   .addChild (_createOpenInBrowser ("https://" + sURL2, "Open IP in browser (https) [may fail]"));

              if (sURL3 != null && !sURL2.equals (sURL3))
              {
                aDiv2.addChild (" ")
                     .addChild (_createOpenInBrowser ("http://" + sURL3,
                                                      "Open reverse lookup in browser (https) [may fail]"));
                aDiv2.addChild (" ")
                     .addChild (_createOpenInBrowser ("https://" + sURL3,
                                                      "Open reverse lookup in browser (https) [may fail]"));
              }
              aNetworkUL.addItem (aDiv1, aDiv2);
            }
          aSWDNSLookup.stop ();
          LOGGER.info ("Finished DNSJava lookup - " +
                       (aRecords == null ? "no results" : aRecords.length + " result records") +
                       " after " +
                       aSWDNSLookup.getMillis () +
                       " milliseconds");
        }

        // Lookup with Java Runtime API
        {
          final StopWatch aSWDNSLookup = StopWatch.createdStarted ();
          InetAddress [] aInetAddresses = null;
          try
          {
            aInetAddresses = InetAddress.getAllByName (aSMPHost.getHost ());
            for (final InetAddress aInetAddress : aInetAddresses)
              if (aInetAddress instanceof Inet4Address)
              {
                final String sURL2 = new IPV4Addr (aInetAddress).getAsString ();
                final InetAddress aNice = InetAddress.getByAddress (aInetAddress.getAddress ());
                final String sURL3 = aNice.getCanonicalHostName ();

                final HCLI aItem = aNetworkUL.addItem ();
                aItem.addChild (div ("IP v4 address: ").addChild (code (sURL2))
                                                       .addChild (" - reverse lookup: ")
                                                       .addChild (code (sURL3)));
                final HCDiv aButtons = div (_createOpenInBrowser ("http://" + sURL2,
                                                                  "Open IP in browser (http) [may fail]"));
                aButtons.addChild (" ")
                        .addChild (_createOpenInBrowser ("https://" + sURL2, "Open IP in browser (https) [may fail]"));
                if (!sURL2.equals (sURL3))
                {
                  aButtons.addChild (" ")
                          .addChild (_createOpenInBrowser ("http://" + sURL3,
                                                           "Open reverse lookup in browser (http) [may fail]"));
                  aButtons.addChild (" ")
                          .addChild (_createOpenInBrowser ("https://" + sURL3,
                                                           "Open reverse lookup in browser (https) [may fail]"));
                }
                aItem.addChild (aButtons);
              }
              else
              {
                final String sURL2 = "[" + aInetAddress.getHostAddress () + "]";
                final InetAddress aNice = InetAddress.getByAddress (aInetAddress.getAddress ());
                final String sURL3 = aNice.getCanonicalHostName ();

                final HCLI aItem = aNetworkUL.addItem ();
                aItem.addChild (div ("IP v6 address: ").addChild (code (sURL2))
                                                       .addChild (" - reverse lookup: ")
                                                       .addChild (code (sURL3)));
                final HCDiv aButtons = div (_createOpenInBrowser ("http://" + sURL2,
                                                                  "Open IP in browser (http) [may fail]"));
                aButtons.addChild (" ")
                        .addChild (_createOpenInBrowser ("https://" + sURL2, "Open IP in browser (https) [may fail]"));

                if (!sURL2.equals (sURL3))
                {
                  aButtons.addChild (" ")
                          .addChild (_createOpenInBrowser ("http://" + sURL3,
                                                           "Open reverse lookup in browser (http) [may fail]"));
                  aButtons.addChild (" ")
                          .addChild (_createOpenInBrowser ("https://" + sURL3,
                                                           "Open reverse lookup in browser (https) [may fail]"));
                }
                aItem.addChild (aButtons);
              }

            // Show only once
            final String sURL4 = sURL1 + (sURL1.endsWith ("/") ? "" : "/") + sParticipantIDUriEncoded;
            aHeaderUL.addItem (div ("Query base URL: ").addChild (code (sURL4)), div (_createOpenInBrowser (sURL4)));
            if (!bXSDValidation)
              aHeaderUL.addItem (badgeWarn ("XML Schema validation of SMP responses is disabled."));
            if (!bVerifySignatures)
              aHeaderUL.addItem (badgeDanger ("Signature verification of SMP responses is disabled."));
          }
          catch (final UnknownHostException ex)
          {
            LOGGER.error ("Failed to resolve SMP host '" +
                          aSMPHost.getHost () +
                          "' for the participant ID '" +
                          sParticipantIDUriEncoded +
                          "'");

            aNodeList.addChild (error (div ("Seems like the participant ID " +
                                            sParticipantIDUriEncoded +
                                            " is not registered to the selected network.")).addChild (BootstrapTechnicalUI.getTechnicalDetailsNode (ex,
                                                                                                                                                    aDisplayLocale))
                                                                                           .addChild (bSMLAutoDetect ? null
                                                                                                                     : div ("Try selecting a different SML - maybe this helps")));

            // Audit failure
            AuditHelper.onAuditExecuteFailure ("participant-information",
                                               sParticipantIDUriEncoded,
                                               "unknown-host",
                                               ex.getMessage ());
            return;
          }
          finally
          {
            aSWDNSLookup.stop ();
            LOGGER.info ("Finished Java Runtime lookup - " +
                         (aInetAddresses == null ? "no results" : aInetAddresses.length + " result records") +
                         " after " +
                         aSWDNSLookup.getMillis () +
                         " milliseconds");
          }
        }
      }

      // Determine all document types
      final ICommonsList <IDocumentTypeIdentifier> aDocTypeIDs = new CommonsArrayList <> ();
      final Wrapper <SMPClientReadOnly> aSMPClient = new Wrapper <> ();
      final Wrapper <BDXRClientReadOnly> aBDXR1Client = new Wrapper <> ();
      final Wrapper <BDXR2ClientReadOnly> aBDXR2Client = new Wrapper <> ();
      final Consumer <? super SMPHttpClientSettings> aHCSModifier = hcs -> hcs.setUserAgent (m_sUserAgent);

      // Show additional information, if the SMP is a phoss SMP
      {
        final StopWatch aSWStatus = StopWatch.createdStarted ();
        final IJsonObject aPhossSMPStatus = PeppolAPIHelper.retrievePhossSMPStatus ("",
                                                                                    aSMPQueryParams,
                                                                                    aHCSModifier);
        aSWStatus.stop ();
        if (aPhossSMPStatus != null)
          _addPhossSMPStatus (aHeaderUL,
                              aPhossSMPStatus,
                              aSMPQueryParams.getSMLInfo (),
                              bShowTime ? _createTimingNode (aSWStatus.getMillis ()) : null);
      }

      {
        final Consumer <GenericJAXBMarshaller <?>> aSMPMarshallerCustomizer = m -> {
          aSMPExceptions.clear ();
          // Remember exceptions
          m.readExceptionCallbacks ().add (aSMPExceptions::add);
        };
        final HCOL aSGOL = new HCOL ();
        final Wrapper <IHCNode> aSGExtensionNode = new Wrapper <> ();
        final SMPExceptionHandler aExceptionHandler = new SMPExceptionHandler (eAPIType);

        try
        {
          final StopWatch aSWGetDocTypes = StopWatch.createdStarted ();

          // Get in original order
          final var aOrigHrefs = PeppolAPIHelper.retrieveAllDocumentTypes ("",
                                                                           aSMPQueryParams,
                                                                           aHCSModifier,
                                                                           bXSDValidation,
                                                                           bVerifySignatures,
                                                                           new ISMPClientCreationCallback ()
                                                                           {
                                                                             public void onPeppolSMPClient (@NonNull final SMPClientReadOnly a)
                                                                             {
                                                                               aSMPClient.set (a);
                                                                             }

                                                                             public void onBDXR1Client (@NonNull final BDXRClientReadOnly a)
                                                                             {
                                                                               aBDXR1Client.set (a);
                                                                             }

                                                                             public void onBDXR2Client (@NonNull final BDXR2ClientReadOnly a)
                                                                             {
                                                                               aBDXR2Client.set (a);
                                                                             }
                                                                           },
                                                                           sHref -> aSGOL.addItem (warn ("The ServiceGroup list contains the duplicate URL ").addChild (code (sHref))),
                                                                           aSMPMarshallerCustomizer,
                                                                           new ISMPExtensionsCallback ()
                                                                           {
                                                                             public void onPeppolSMPExtension (final com.helger.xsds.peppol.smp1.@NonNull ExtensionType aExtension)
                                                                             {
                                                                               aSGExtensionNode.set (new HCPrismJS (EPrismLanguage.MARKUP).addChild (XMLWriter.getNodeAsString (aExtension.getAny ())));
                                                                             }

                                                                             public void onBDXR1Extension (@NonNull final List <com.helger.xsds.bdxr.smp1.@NonNull ExtensionType> aExtensionList)
                                                                             {
                                                                               final HCUL aUL = new HCUL ();
                                                                               for (final var aExt : aExtensionList)
                                                                                 if (aExt.getAny () != null)
                                                                                 {
                                                                                   if (aExt.getAny () instanceof final Element aElement)
                                                                                     aUL.addItem (new HCPrismJS (EPrismLanguage.MARKUP).addChild (XMLWriter.getNodeAsString (aElement)));
                                                                                   else
                                                                                     aUL.addItem (code (aExt.getAny ()
                                                                                                            .toString ()));
                                                                                 }
                                                                               if (aUL.hasChildren ())
                                                                                 aSGExtensionNode.set (aUL);
                                                                             }

                                                                             public void onBDXR2Extension (@NonNull final List <com.helger.xsds.bdxr.smp2.ec.@NonNull SMPExtensionType> aExtensionList)
                                                                             {
                                                                               final HCUL aUL = new HCUL ();
                                                                               for (final var aExt : aExtensionList)
                                                                                 if (aExt.getExtensionContent () != null)
                                                                                 {
                                                                                   final Object aAny = aExt.getExtensionContent ()
                                                                                                           .getAny ();
                                                                                   if (aAny != null)
                                                                                   {
                                                                                     if (aAny instanceof final Element aElement)
                                                                                       aUL.addItem (new HCPrismJS (EPrismLanguage.MARKUP).addChild (XMLWriter.getNodeAsString (aElement)));
                                                                                     else
                                                                                       aUL.addItem (code (aAny.toString ()));
                                                                                   }
                                                                                 }
                                                                               if (aUL.hasChildren ())
                                                                                 aSGExtensionNode.set (aUL);
                                                                             }
                                                                           },
                                                                           aExceptionHandler);
          // Sort for consistency by "clean href"
          final ICommonsSortedMap <String, String> aSortedHrefs = aOrigHrefs == null ? new CommonsTreeMap <> ()
                                                                                     : new CommonsTreeMap <> (aOrigHrefs);

          aSWGetDocTypes.stop ();

          LOGGER.info ("Participant information of '" +
                       aParticipantID.getURIEncoded () +
                       "' returned " +
                       aSortedHrefs.size () +
                       " entries");

          final HCH3 aH3 = h3 ("Document Type list (" + _getEntries (aSortedHrefs.size ()) + ")");
          if (bShowTime)
            aH3.addChild (" ").addChild (_createTimingNode (aSWGetDocTypes.getMillis ()));
          aNodeList.addChild (aH3);

          final String sSMPQueryBaseURL = aSMPQueryParams.getSMPHostURI ().toString ();
          final String sSMPQueryBaseURLLC = sSMPQueryBaseURL.toLowerCase (Locale.US);
          final String sPathStart1 = "/" + aParticipantID.getURIEncoded () + "/services/";
          final String sPathStart2 = "/" + aParticipantID.getURIPercentEncoded () + "/services/";

          // Show all ServiceGroup hrefs
          for (final var aEntry : aSortedHrefs.entrySet ())
          {
            final String sCleanHref = aEntry.getKey ();
            final String sOriginalHref = aEntry.getValue ();

            final HCLI aLI = aSGOL.addItem ();

            // Find one or the other
            String sSearch = sPathStart1;
            int nPathStart = StringHelper.getIndexOfIgnoreCase (sCleanHref, sSearch, Locale.US);
            if (nPathStart < 0)
            {
              sSearch = sPathStart2;
              nPathStart = StringHelper.getIndexOfIgnoreCase (sCleanHref, sSearch, Locale.US);
            }

            if (nPathStart >= 0)
            {
              // Okay, the URL looks good
              final String sDocType = sCleanHref.substring (nPathStart + sSearch.length ());
              final IDocumentTypeIdentifier aDocType = aSMPQueryParams.getIF ().parseDocumentTypeIdentifier (sDocType);
              if (aDocType != null)
              {
                aDocTypeIDs.add (aDocType);

                final HCDiv aHeadlineDiv = aLI.addAndReturnChild (div (NiceNameUI.createDocTypeID (aDocType, false)));
                aHeadlineDiv.addChild (_createWhitespaceBadge ("document type href", sOriginalHref, sCleanHref));
                final BootstrapButton aToggle = aHeadlineDiv.addAndReturnChild (new BootstrapButton (EBootstrapButtonType.DEFAULT,
                                                                                                     EBootstrapButtonSize.SMALL).addChild ("Toggle Details")
                                                                                                                                .addClass (CBootstrapCSS.MS_3)
                                                                                                                                .addClass (CBootstrapCSS.MY_1));
                final HCDiv aDetailsDiv = aLI.addAndReturnChild (div ().addClasses (CBootstrapCSS.CONTAINER,
                                                                                    CBootstrapCSS.P_0,
                                                                                    CBootstrapCSS.M_0));
                // Make sure the URL can be copied
                aDetailsDiv.addChild (div ("URL: ").addChild (code (sOriginalHref)));
                aDetailsDiv.addChild (div ("Document Type ID: ").addChild (code (aDocType.getURIEncoded ())));
                aDetailsDiv.addChild (div (_createOpenInBrowser (sOriginalHref)));
                BootstrapCollapseHelper.makeCollapsible (aToggle, aDetailsDiv);
              }
              else
              {
                // Try with fallback parsing to show as many details as possible
                final IDocumentTypeIdentifier aSimpleDocType = SimpleIdentifierFactory.INSTANCE.parseDocumentTypeIdentifier (sDocType);
                if (aSimpleDocType != null)
                  aDocTypeIDs.add (aSimpleDocType);

                aLI.addChild (div (code (sCleanHref)).addChild (_createWhitespaceBadge ("document type href",
                                                                                        sOriginalHref,
                                                                                        sCleanHref)));
                aLI.addChild (error ("The document type ").addChild (code (sDocType))
                                                          .addChild (" could not be interpreted as a structured document type!"));
              }

              // Case-insensitive starts-with
              if (!sOriginalHref.toLowerCase (Locale.US).startsWith (sSMPQueryBaseURLLC))
              {
                // The SMP spec means: should point to a site signed with the same Peppol SMP cert
                aLI.addChild (warn ("The document type-specific base URL differs from the SML determined base URL"));
              }
            }
            else
            {
              // The provided URL is bogus
              aLI.addChild (error ().addChildren (div ("Contained href does not match the rules!"),
                                                  div ("Found href: ").addChild (code (sCleanHref))
                                                                      .addChild (_createWhitespaceBadge ("document type href",
                                                                                                         sOriginalHref,
                                                                                                         sCleanHref)),
                                                  div ("Expected path part: ").addChild (code (sPathStart1))
                                                                              .addChild (" or ")
                                                                              .addChild (code (sPathStart2))));
            }
          }
          if (!aSGOL.hasChildren ())
          {
            aSGOL.addItem (warn ().addChildren (div ().addChild ("No service group entries were found for ")
                                                      .addChild (code (aParticipantID.getURIEncoded ()))
                                                      .addChild ("."),
                                                div ("This means the participant is registered but has no receiving capabilities.")));
          }

          aNodeList.addChild (aSGOL);

          // Put Extension outside of ordered list
          if (aSGExtensionNode.isSet ())
            aNodeList.addChild (div ("Extension: ").addChild (aSGExtensionNode.get ()));

          // Show error box (if any)
          if (aExceptionHandler.hasResultNode ())
            aNodeList.addChild (aExceptionHandler.getResultNode ());
        }
        catch (final RuntimeException ex)
        {
          LOGGER.info ("Participant DocTypes Error", ex);

          final BootstrapErrorBox aErrorBox = error (div ("Error querying SMP.")).addChild (BootstrapTechnicalUI.getTechnicalDetailsNode (ex,
                                                                                                                                          aDisplayLocale));
          for (final JAXBException aItem : aSMPExceptions)
            aErrorBox.addChild (BootstrapTechnicalUI.getTechnicalDetailsNode (aItem, aDisplayLocale));
          aNodeList.addChild (aErrorBox);

          // Audit failure
          AuditHelper.onAuditExecuteFailure ("participant-doctypes",
                                             sParticipantIDUriEncoded,
                                             ex.getClass (),
                                             ex.getMessage ());
        }
      }

      // List document type details
      if (aDocTypeIDs.isNotEmpty ())
      {
        final MutableInt aAPCertificateIndex = new MutableInt (0);
        final ICommonsOrderedMap <X509Certificate, String> aAllUsedAPCertifiactes = new CommonsLinkedHashMap <> ();
        final MutableInt aSMPCertificateIndex = new MutableInt (0);
        final ICommonsOrderedMap <X509Certificate, String> aAllUsedSMPCertifiactes = new CommonsLinkedHashMap <> ();
        long nTotalDurationMillis = 0;

        aNodeList.addChild (h3 ("Document Type details (" + _getEntries (aDocTypeIDs.size ()) + ")"));
        final HCOL aULDocTypeIDs = new HCOL ();
        for (final IDocumentTypeIdentifier aDocTypeID : aDocTypeIDs.getSortedInline (IDocumentTypeIdentifier.comparator ()))
        {
          final HCDiv aDocTypeDiv = div (NiceNameUI.createDocTypeID (aDocTypeID, true));
          final HCLI aLIDocTypeID = aULDocTypeIDs.addAndReturnItem (aDocTypeDiv);

          LOGGER.info ("Now SMP querying '" +
                       aParticipantID.getURIEncoded () +
                       "' / '" +
                       aDocTypeID.getURIEncoded () +
                       "' with NAPTR lookup");

          final StopWatch aSWGetDetails = StopWatch.createdStarted ();
          try
          {
            switch (eAPIType)
            {
              case PEPPOL:
              {
                final ISMPFollowRedirectCallback aRedirectCB = (bFollow, sHref) -> {
                  if (bFollow)
                  {
                    final HCUL aSubUL = aLIDocTypeID.addAndReturnChild (new HCUL ());
                    aSubUL.addItem (div ().addChild (badgeInfo ("SMP Redirect"))
                                          .addChild (" to ")
                                          .addChild (code (sHref)));
                  }
                };

                // Get all endpoints - no wildcard interpretation needed
                final var aSSM = aSMPClient.get ().getServiceMetadataOrNull (aParticipantID, aDocTypeID, aRedirectCB);
                aSWGetDetails.stop ();
                if (aSSM != null)
                {
                  // Determine the signature algorithm used
                  final String sSignatureHashAlgo = XMLDSig10Helper.getSigningAlgorithmString (aSSM.getSignature ());
                  // Must be SHA-256
                  if (!"http://www.w3.org/2001/04/xmldsig-more#rsa-sha256".equals (sSignatureHashAlgo))
                  {
                    LOGGER.warn ("Found usage of the wrong signature algorithm '" +
                                 LogEscapeHelper.getEscaped (sSignatureHashAlgo) +
                                 "'");
                    aLIDocTypeID.addChild (error (div ("Using the wrong signature algorithm: ").addChild (code (sSignatureHashAlgo))));
                  }

                  final X509Certificate aSMPCert = XMLDSig10Helper.getSigningCertificate (aSSM.getSignature ());
                  final String sSMPCertIndex = aAllUsedSMPCertifiactes.computeIfAbsent (aSMPCert,
                                                                                        k -> Integer.toString (aSMPCertificateIndex.incAndGet ()));
                  if (aSMPCert != null)
                  {
                    aLIDocTypeID.addChild (new HCA ().setHref (new URLBuilder ().anchor ("smpcert" + sSMPCertIndex)
                                                                                .build ())
                                                     .addChild ("SMP Signing Certificate: #" + sSMPCertIndex));
                  }

                  final var aSM = aSSM.getServiceMetadata ();
                  if (aSM.getRedirect () != null)
                  {
                    final String sRedirectHref = aSM.getRedirect ().getHref ();
                    aLIDocTypeID.addChild (div ("Redirect to ").addChild (sRedirectHref)
                                                               .addChild (_createWhitespaceBadge ("redirect URL",
                                                                                                  sRedirectHref)));
                  }
                  else
                    if (aSM.getServiceInformation () != null)
                    {
                      // For all processes
                      final HCUL aULProcessID = new HCUL ();
                      for (final var aProcess : aSM.getServiceInformation ().getProcessList ().getProcess ())
                        if (aProcess.getProcessIdentifier () != null)
                        {
                          final IHCLI <?> aLIProcessID = aULProcessID.addItem ();
                          aLIProcessID.addChild (div ("Process ID: ").addChild (NiceNameUI.createProcessID (aDocTypeID,
                                                                                                            SimpleProcessIdentifier.wrap (aProcess.getProcessIdentifier ()),
                                                                                                            true)));
                          final HCUL aULEndpoint = new HCUL ();
                          // For all endpoints of the process
                          for (final var aEndpoint : aProcess.getServiceEndpointList ().getEndpoint ())
                          {
                            final IHCLI <?> aLIEndpoint = aULEndpoint.addItem ();

                            // Endpoint URL
                            final String sEndpointRef = aEndpoint.getEndpointReference () == null ? null
                                                                                                  : W3CEndpointReferenceHelper.getAddress (aEndpoint.getEndpointReference ());
                            _printSMPEndpointURL (aLIEndpoint, sEndpointRef, true);

                            // Valid from
                            _printSMPActivationDate (aLIEndpoint,
                                                     aEndpoint.getServiceActivationDate (),
                                                     aDisplayLocale);

                            // Valid to
                            _printSMPExpirationDate (aLIEndpoint,
                                                     aEndpoint.getServiceExpirationDate (),
                                                     aDisplayLocale);

                            // Transport profile
                            _printSMPTransportProfile (aLIEndpoint, aEndpoint.getTransportProfile ());

                            // Technical infos
                            _printSMPTecInfo (aLIEndpoint,
                                              aEndpoint.getTechnicalInformationUrl (),
                                              aEndpoint.getTechnicalContactUrl ());

                            // Certificate (also add null values)
                            final X509Certificate aAPCert = new CertificateDecodeHelper ().source (aEndpoint.getCertificate ())
                                                                                          .pemEncoded (true)
                                                                                          .getDecodedOrNull ();
                            final String sAPCertIndex = aAllUsedAPCertifiactes.computeIfAbsent (aAPCert,
                                                                                                k -> Integer.toString (aAPCertificateIndex.incAndGet ()));
                            if (aAPCert != null)
                            {
                              aLIEndpoint.addChild (new HCA ().setHref (new URLBuilder ().anchor ("apcert" +
                                                                                                  sAPCertIndex)
                                                                                         .build ())
                                                              .addChild ("AP Certificate: #" + sAPCertIndex));
                            }
                          }
                          aLIProcessID.addChild (aULEndpoint);
                        }
                      aLIDocTypeID.addChild (aULProcessID);
                    }
                    else
                      aLIDocTypeID.addChild (error ("Response is neither a Redirect nor a ServiceInformation"));
                }
                else
                {
                  aLIDocTypeID.addChild (error ("Failed to read service metadata from SMP (not found)"));
                }
                break;
              }
              case OASIS_BDXR_V1:
              {
                final var aSSM = aBDXR1Client.get ().getServiceMetadataOrNull (aParticipantID, aDocTypeID);
                aSWGetDetails.stop ();
                if (aSSM != null)
                {
                  final X509Certificate aSMPCert = XMLDSig10Helper.getSigningCertificate (aSSM.getSignature ());
                  final String sSMPCertIndex = aAllUsedSMPCertifiactes.computeIfAbsent (aSMPCert,
                                                                                        k -> Integer.toString (aSMPCertificateIndex.incAndGet ()));
                  if (aSMPCert != null)
                  {
                    aLIDocTypeID.addChild (new HCA ().setHref (new URLBuilder ().anchor ("smpcert" + sSMPCertIndex)
                                                                                .build ())
                                                     .addChild ("SMP Signing Certificate: #" + sSMPCertIndex));
                  }

                  final var aSM = aSSM.getServiceMetadata ();
                  if (aSM.getRedirect () != null)
                  {
                    final String sRedirectHref = aSM.getRedirect ().getHref ();
                    aLIDocTypeID.addChild (div ("Redirect to ").addChild (code (sRedirectHref))
                                                               .addChild (_createWhitespaceBadge ("redirect URL",
                                                                                                  sRedirectHref)));
                  }
                  else
                  {
                    // For all processes
                    final HCUL aULProcessID = new HCUL ();
                    for (final var aProcess : aSM.getServiceInformation ().getProcessList ().getProcess ())
                      if (aProcess.getProcessIdentifier () != null)
                      {
                        final IHCLI <?> aLIProcessID = aULProcessID.addItem ();
                        aLIProcessID.addChild (div ("Process ID: ").addChild (NiceNameUI.createProcessID (aDocTypeID,
                                                                                                          new SimpleProcessIdentifier (aProcess.getProcessIdentifier ()
                                                                                                                                               .getScheme (),
                                                                                                                                       aProcess.getProcessIdentifier ()
                                                                                                                                               .getValue ()),
                                                                                                          true)));
                        final HCUL aULEndpoint = new HCUL ();
                        // For all endpoints of the process
                        for (final var aEndpoint : aProcess.getServiceEndpointList ().getEndpoint ())
                        {
                          final IHCLI <?> aLIEndpoint = aULEndpoint.addItem ();

                          // Endpoint URL
                          _printSMPEndpointURL (aLIEndpoint, aEndpoint.getEndpointURI (), false);

                          // Valid from
                          _printSMPActivationDate (aLIEndpoint, aEndpoint.getServiceActivationDate (), aDisplayLocale);

                          // Valid to
                          _printSMPExpirationDate (aLIEndpoint, aEndpoint.getServiceExpirationDate (), aDisplayLocale);

                          // Transport profile
                          _printSMPTransportProfile (aLIEndpoint, aEndpoint.getTransportProfile ());

                          // Technical infos
                          _printSMPTecInfo (aLIEndpoint,
                                            aEndpoint.getTechnicalInformationUrl (),
                                            aEndpoint.getTechnicalContactUrl ());

                          // Certificate (also add null values)
                          final X509Certificate aAPCert = new CertificateDecodeHelper ().source (aEndpoint.getCertificate ())
                                                                                        .pemEncoded (false)
                                                                                        .getDecodedOrNull ();
                          final String sAPCertIndex = aAllUsedAPCertifiactes.computeIfAbsent (aAPCert,
                                                                                              k -> Integer.toString (aAPCertificateIndex.incAndGet ()));
                          if (aAPCert != null)
                          {
                            aLIEndpoint.addChild (new HCA ().setHref (new URLBuilder ().anchor ("apcert" + sAPCertIndex)
                                                                                       .build ())
                                                            .addChild ("AP Certificate: #" + sAPCertIndex));
                          }
                        }
                        aLIProcessID.addChild (aULEndpoint);
                      }
                    aLIDocTypeID.addChild (aULProcessID);
                  }
                }
                else
                {
                  aLIDocTypeID.addChild (error ("Failed to read service metadata from SMP (not found)"));
                }
                break;
              }
              case OASIS_BDXR_V2:
              {
                final var aSSM = aBDXR2Client.get ().getServiceMetadataOrNull (aParticipantID, aDocTypeID);
                aSWGetDetails.stop ();
                if (aSSM != null)
                {
                  // Multiple signatures may be present
                  for (final var aSignature : aSSM.getSignature ())
                  {
                    final X509Certificate aSMPCert = XMLDSig10Helper.getSigningCertificate (aSignature);
                    final String sSMPCertIndex = aAllUsedSMPCertifiactes.computeIfAbsent (aSMPCert,
                                                                                          k -> Integer.toString (aSMPCertificateIndex.incAndGet ()));
                    if (aSMPCert != null)
                    {
                      aLIDocTypeID.addChild ("SMP Signing Certificate: #" + sSMPCertIndex);
                    }
                  }

                  // TODO
                }
                break;
              }
            }
          }
          catch (final SMPClientBadResponseException ex)
          {
            if (LOGGER.isDebugEnabled ())
              LOGGER.debug ("Participant Information Error", ex);
            else
              LOGGER.warn ("Participant Information Error: " +
                           ex.getClass ().getName () +
                           " - " +
                           LogEscapeHelper.getEscaped (ex.getMessage ()));

            final BootstrapErrorBox aErrorBox = error (div ("Error querying SMP. Try disabling 'XML Schema validation'.")).addChild (BootstrapTechnicalUI.getTechnicalDetailsNode (ex,
                                                                                                                                                                                   aDisplayLocale));
            for (final JAXBException aItem : aSMPExceptions)
              aErrorBox.addChild (BootstrapTechnicalUI.getTechnicalDetailsNode (aItem, aDisplayLocale));
            aLIDocTypeID.addChild (aErrorBox);

            // Audit failure
            AuditHelper.onAuditExecuteFailure ("participant-information",
                                               sParticipantIDUriEncoded,
                                               ex.getClass (),
                                               ex.getMessage ());
          }
          catch (final SMPClientException ex)
          {
            if (LOGGER.isDebugEnabled ())
              LOGGER.debug ("Participant Information Error", ex);
            else
              LOGGER.warn ("Participant Information Error: " +
                           ex.getClass ().getName () +
                           " - " +
                           LogEscapeHelper.getEscaped (ex.getMessage ()),
                           ex);

            final BootstrapErrorBox aErrorBox = error (div ("Error querying SMP.")).addChild (BootstrapTechnicalUI.getTechnicalDetailsNode (ex,
                                                                                                                                            aDisplayLocale));
            for (final JAXBException aItem : aSMPExceptions)
              aErrorBox.addChild (BootstrapTechnicalUI.getTechnicalDetailsNode (aItem, aDisplayLocale));
            aLIDocTypeID.addChild (aErrorBox);

            // Audit failure
            AuditHelper.onAuditExecuteFailure ("participant-information",
                                               sParticipantIDUriEncoded,
                                               ex.getClass (),
                                               ex.getMessage ());
          }

          if (bShowTime)
            aDocTypeDiv.addChild (" ").addChild (_createTimingNode (aSWGetDetails.getMillis ()));
          nTotalDurationMillis += aSWGetDetails.getMillis ();
        }
        aNodeList.addChild (aULDocTypeIDs);

        if (bShowTime)
          aNodeList.addChild (div ("Overall time: ").addChild (_createTimingNode (nTotalDurationMillis)));

        // Show AP certificate details
        {
          aNodeList.addChild (h3 ("Endpoint AP Certificate details"));
          if (aAllUsedAPCertifiactes.isEmpty ())
          {
            aNodeList.addChild (warn ("No Endpoint AP Certificate information was found."));
          }
          else
          {
            final HCUL aULCerts = new HCUL ();
            for (final var aEntry : aAllUsedAPCertifiactes.entrySet ())
            {
              final X509Certificate aEndpointCert = aEntry.getKey ();
              final String sCertIndex = aEntry.getValue ();

              final IHCLI <?> aLICert = aULCerts.addItem ();

              final HCDiv aHeadlineDiv = aLICert.addAndReturnChild (div ("AP Certificate #" + sCertIndex));
              aHeadlineDiv.addChild (new HCA ().setName ("apcert" + sCertIndex));

              if (aEndpointCert != null)
              {
                // Toggle button
                final BootstrapButton aToggle = aHeadlineDiv.addAndReturnChild (new BootstrapButton (EBootstrapButtonType.DEFAULT,
                                                                                                     EBootstrapButtonSize.SMALL).addChild ("Toggle Details")
                                                                                                                                .addClass (CBootstrapCSS.MS_3));

                // The owner should always be visible
                final BootstrapCard aOwner = new BootstrapCard ();
                aOwner.createAndAddHeader ()
                      .addChild ("Certificate owner: ")
                      .addChild (CertificateUI.getCertOwnerDetails (aEndpointCert, aDisplayLocale));
                aLICert.addChild (aOwner);

                final HCDiv aCertDetailsDiv = div ();
                BootstrapCollapseHelper.makeCollapsible (aToggle, aCertDetailsDiv);

                aCertDetailsDiv.addChild (CertificateUI.createCertificateDetailsTable (null,
                                                                                       aEndpointCert,
                                                                                       aNowDateTime,
                                                                                       aDisplayLocale));

                if (eAPIType == ESMPAPIType.PEPPOL)
                {
                  // Check Peppol certificate status
                  // * Do not cache
                  // * Use global certificate check mode
                  final ECertificateCheckResult eCertStatus = PEPPOL_CA_AP_FULL.checkCertificate (aEndpointCert,
                                                                                                  aNowDateTime,
                                                                                                  ETriState.FALSE,
                                                                                                  null);
                  if (eCertStatus.isValid ())
                    aCertDetailsDiv.addChild (success ("The Endpoint Certificate appears to be a valid Peppol AP certificate."));
                  else
                  {
                    // TODO add Nemhandel check here
                    // Don't collapse the error
                    aLICert.addChild (error ().addChild (div ("The Endpoint Certificate appears to be an invalid Peppol AP certificate. Reason: " +
                                                              eCertStatus.getReason ())));
                  }
                }

                // add PEM representation as well
                aCertDetailsDiv.addChild (CertificateUI.createCertificatePEMControl (aEndpointCert));

                // Add as last - in case errors happen
                aLICert.addChild (aCertDetailsDiv);
              }
              else
              {
                aLICert.addChild (error ("Failed to interpret the data as a X509 certificate"));
              }
            }
            aNodeList.addChild (aULCerts);
          }
        }

        // Show SMP Certificate details
        {
          aNodeList.addChild (h3 ("SMP Signing Certificate details"));
          if (aAllUsedSMPCertifiactes.isEmpty ())
          {
            aNodeList.addChild (warn ("No SMP Signing Certificate information was found."));
          }
          else
          {
            final HCUL aULCerts = new HCUL ();
            for (final var aEntry : aAllUsedSMPCertifiactes.entrySet ())
            {
              final X509Certificate aSMPCert = aEntry.getKey ();
              final String sCertIndex = aEntry.getValue ();

              final IHCLI <?> aLICert = aULCerts.addItem ();

              final HCDiv aHeadlineDiv = aLICert.addAndReturnChild (div ("SMP Signing Certificate #" + sCertIndex));
              aHeadlineDiv.addChild (new HCA ().setName ("smpcert" + sCertIndex));

              if (aSMPCert != null)
              {
                // Toggle button
                final BootstrapButton aToggle = aHeadlineDiv.addAndReturnChild (new BootstrapButton (EBootstrapButtonType.DEFAULT,
                                                                                                     EBootstrapButtonSize.SMALL).addChild ("Toggle Details")
                                                                                                                                .addClass (CBootstrapCSS.MS_3));

                // The owner should always be visible
                final BootstrapCard aOwner = new BootstrapCard ();
                aOwner.createAndAddHeader ()
                      .addChild ("Certificate owner: ")
                      .addChild (CertificateUI.getCertOwnerDetails (aSMPCert, aDisplayLocale));
                aLICert.addChild (aOwner);

                final HCDiv aCertDetailsDiv = div ();
                BootstrapCollapseHelper.makeCollapsible (aToggle, aCertDetailsDiv);

                aCertDetailsDiv.addChild (CertificateUI.createCertificateDetailsTable (null,
                                                                                       aSMPCert,
                                                                                       aNowDateTime,
                                                                                       aDisplayLocale));

                if (eAPIType == ESMPAPIType.PEPPOL)
                {
                  // Check Peppol certificate status
                  // * Do not cache
                  // * Use global certificate check mode
                  final ECertificateCheckResult eCertStatus = PEPPOL_CA_SMP_FULL.checkCertificate (aSMPCert,
                                                                                                   aNowDateTime,
                                                                                                   ETriState.FALSE,
                                                                                                   null);
                  if (eCertStatus.isValid ())
                    aCertDetailsDiv.addChild (success ("The SMP Signing Certificate appears to be a valid Peppol SMP certificate."));
                  else
                  {
                    // TODO add Nemhandel check here
                    // Don't collapse the error
                    aLICert.addChild (error ().addChild (div ("The SMP Signing Certificate appears to be an invalid Peppol SMP certificate. Reason: " +
                                                              eCertStatus.getReason ())));
                  }
                }

                // add PEM representation as well
                aCertDetailsDiv.addChild (CertificateUI.createCertificatePEMControl (aSMPCert));

                // Add as last - in case errors happen
                aLICert.addChild (aCertDetailsDiv);
              }
              else
              {
                aLICert.addChild (error ("Failed to interpret the data as a X509 certificate"));
              }
            }
            aNodeList.addChild (aULCerts);
          }
        }
      }

      // Query for Business Card (only in the Peppol Network)
      if (bQueryBusinessCard && aSMPQueryParams.getPeppolNetwork () != null)
      {
        EFamFamFlagIcon.registerResourcesForThisRequest ();

        final StopWatch aSWGetBC = StopWatch.createdStarted ();
        aNodeList.addChild (h3 ("Business Card details"));

        final SMPExceptionHandler aExceptionHandler = new SMPExceptionHandler (eAPIType);
        final byte [] aBCBytes = PeppolAPIHelper.retrieveBusinessCardBytes ("",
                                                                            aSMPQueryParams,
                                                                            aHCSModifier,
                                                                            new FeedbackCallbackAddToNode (aNodeList,
                                                                                                           aDisplayLocale),
                                                                            aExceptionHandler);
        aSWGetBC.stop ();

        if (aBCBytes != null)
        {
          final ICommonsList <JAXBException> aPDExceptions = new CommonsArrayList <> ();
          final IPDBusinessCardMarshallerCustomizer aPMarshallerCustomizer = (m, v) -> {
            m.setValidationEventHandler (new DoNothingValidationEventHandler ());
            // Remember errors
            aPDExceptions.clear ();
            m.readExceptionCallbacks ().set (aPDExceptions::add);
            m.setCharset (StandardCharsets.UTF_8);
          };

          final PDBusinessCard aBC = PDBusinessCardHelper.parseBusinessCard (aBCBytes, aPMarshallerCustomizer);
          if (aBC == null)
          {
            final BootstrapErrorBox aError = error ("Failed to parse the response data as a Business Card.");
            for (final JAXBException aItem : aPDExceptions)
              aError.addChild (BootstrapTechnicalUI.getTechnicalDetailsNode (aItem, aDisplayLocale));
            aNodeList.addChild (aError);

            if (bShowTime)
              aNodeList.addChild (div (_createTimingNode (aSWGetBC.getMillis ())));

            final String sBC = new String (aBCBytes, StandardCharsets.UTF_8);
            if (StringHelper.isNotEmpty (sBC))
              aNodeList.addChild (new HCPrismJS (EPrismLanguage.MARKUP).addChild (sBC));
            LOGGER.error ("Failed to parse BC:\n" + sBC);
          }
          else
            if (aBC.businessEntities ().isEmpty ())
            {
              final BootstrapWarnBox aWarnBox = warn ("A valid Business Card was found, but it is empty.");
              if (bShowTime)
                aWarnBox.addChild (" [").addChild (_createTimingNode (aSWGetBC.getMillis ())).addChild ("]");
              aNodeList.addChild (aWarnBox);
            }
            else
            {
              final HCH4 aH4 = h4 ("Business Card contains " +
                                   (aBC.businessEntities ().size () > 0 ? "1 entity"
                                                                        : aBC.businessEntities ().size () +
                                                                          " entities"));
              if (bShowTime)
                aH4.addChild (" ").addChild (_createTimingNode (aSWGetBC.getMillis ()));
              aNodeList.addChild (aH4);

              final String sBCURL = PeppolAPIHelper.getBusinessCardURL (aSMPQueryParams);
              final HCDiv aButtonDiv = aNodeList.addAndReturnChild (div (_createOpenInBrowser (sBCURL)).addClass (CBootstrapCSS.MY_2));

              final EPeppolNetwork ePN = aSMPQueryParams.getPeppolNetwork ();
              if (ePN != null)
              {
                aButtonDiv.addChild (" ")
                          .addChild (_createOpenInBrowser (ePN.getDirectoryURL () +
                                                           "/participant/" +
                                                           aParticipantID.getURIPercentEncoded (),
                                                           "Show in Peppol Directory"));
              }

              final HCUL aUL = new HCUL ();
              for (final PDBusinessEntity aEntity : aBC.businessEntities ())
              {
                final BootstrapTable aBCTable = new BootstrapTable ().setCondensed (true)
                                                                     .setBordered (true)
                                                                     .addClass (CBootstrapCSS.W_AUTO);

                // Name
                for (final PDName aName : aEntity.names ())
                {
                  final Locale aLanguage = LanguageCache.getInstance ().getLanguage (aName.getLanguageCode ());
                  final String sLanguageName = aLanguage == null ? ""
                                                                 : " (" +
                                                                   aLanguage.getDisplayLanguage (aDisplayLocale) +
                                                                   ")";

                  aBCTable.addBodyRow ()
                          .addCell ("Name" + sLanguageName)
                          .addCell (HCTextNode.createOnDemand (aName.getName ()),
                                    _createWhitespaceBadge ("name", aName.getName ()));
                }

                // Country
                {
                  final String sCountryCode = aEntity.getCountryCode ();
                  final Locale aCountryCode = CountryCache.getInstance ().getCountry (sCountryCode);
                  final String sCountryName = aCountryCode == null ? sCountryCode
                                                                   : aCountryCode.getDisplayCountry (aDisplayLocale) +
                                                                     " (" +
                                                                     sCountryCode +
                                                                     ")";
                  final EFamFamFlagIcon eIcon = EFamFamFlagIcon.getFromIDOrNull (sCountryCode);
                  aBCTable.addBodyRow ()
                          .addCell ("Country")
                          .addCell (span (sCountryName + " ").addChild (eIcon == null ? null : eIcon.getAsNode ())
                                                             .addChild (_createWhitespaceBadge ("country code",
                                                                                                sCountryCode)));
                }

                // Geo info
                if (aEntity.hasGeoInfo ())
                {
                  aBCTable.addBodyRow ()
                          .addCell ("Geographical information")
                          .addCell (new HCNodeList ().addChildren (HCExtHelper.nl2brList (aEntity.getGeoInfo ()))
                                                     .addChild (_createWhitespaceBadge ("geographical information",
                                                                                        aEntity.getGeoInfo ())));
                }
                // Additional IDs
                if (aEntity.identifiers ().isNotEmpty ())
                {
                  final BootstrapTable aIDTab = new BootstrapTable ().setCondensed (true)
                                                                     .setBordered (true)
                                                                     .addClass (CBootstrapCSS.W_AUTO);
                  aIDTab.addHeaderRow ().addCells ("Scheme", "Value");
                  for (final PDIdentifier aItem : aEntity.identifiers ())
                  {
                    // Avoid empty rows
                    if (StringHelper.isNotEmpty (aItem.getScheme ()) || StringHelper.isNotEmpty (aItem.getValue ()))
                      aIDTab.addBodyRow ()
                            .addCell (HCTextNode.createOnDemand (aItem.getScheme ()),
                                      _createWhitespaceBadge ("identifier scheme", aItem.getScheme ()))
                            .addCell (HCTextNode.createOnDemand (aItem.getValue ()),
                                      _createWhitespaceBadge ("identifier value", aItem.getValue ()));
                  }
                  if (aIDTab.hasBodyRows ())
                    aBCTable.addBodyRow ().addCell ("Additional identifiers").addCell (aIDTab);
                }
                // Website URLs
                if (aEntity.websiteURIs ().isNotEmpty ())
                {
                  final HCUL aWebsites = new HCUL ();
                  for (final String sItem : aEntity.websiteURIs ())
                    if (StringHelper.isNotEmpty (sItem))
                      aWebsites.addItem (div (HCA.createLinkedWebsite (sItem, HC_Target.BLANK)).addChild (
                                                                                                          _createWhitespaceBadge ("website URL",
                                                                                                                                  sItem)));
                  if (aWebsites.hasChildren ())
                    aBCTable.addBodyRow ().addCell ("Website URLs").addCell (aWebsites);
                }
                // Contacts
                if (aEntity.contacts ().isNotEmpty ())
                {
                  final BootstrapTable aContactTab = new BootstrapTable ().setCondensed (true)
                                                                          .setBordered (true)
                                                                          .addClass (CBootstrapCSS.W_AUTO);
                  aContactTab.addHeaderRow ().addCells ("Type", "Name", "Phone", "Email");
                  for (final PDContact aItem : aEntity.contacts ())
                  {
                    // Avoid empty rows
                    if (aItem.hasAnyElementSet ())
                      aContactTab.addBodyRow ()
                                 .addCell (HCTextNode.createOnDemand (aItem.getType ()),
                                           _createWhitespaceBadge ("contact type", aItem.getType ()))
                                 .addCell (HCTextNode.createOnDemand (aItem.getName ()),
                                           _createWhitespaceBadge ("contact name", aItem.getName ()))
                                 .addCell (HCTextNode.createOnDemand (aItem.getPhoneNumber ()),
                                           _createWhitespaceBadge ("contact phone number", aItem.getPhoneNumber ()))
                                 .addCell (HCA_MailTo.createLinkedEmail (aItem.getEmail ()),
                                           _createWhitespaceBadge ("contact email address", aItem.getEmail ()));
                  }
                  if (aContactTab.hasBodyRows ())
                    aBCTable.addBodyRow ().addCell ("Contact points").addCell (aContactTab);
                }
                if (aEntity.hasAdditionalInfo ())
                {
                  aBCTable.addBodyRow ()
                          .addCell ("Additional information")
                          .addCell (new HCNodeList ().addChildren (HCExtHelper.nl2brList (aEntity.getAdditionalInfo ()))
                                                     .addChild (_createWhitespaceBadge ("additional information",
                                                                                        aEntity.getAdditionalInfo ())));
                }
                if (aEntity.hasRegistrationDate ())
                {
                  aBCTable.addBodyRow ()
                          .addCell ("Registration date")
                          .addCell (PDTToString.getAsString (aEntity.getRegistrationDate (), aDisplayLocale));
                }

                aUL.addItem (aBCTable);
              }
              aNodeList.addChild (aUL);
            }
        }
        else
        {
          // Show error box (if any)
          if (aExceptionHandler.hasResultNode ())
            aNodeList.addChild (aExceptionHandler.getResultNode ());
        }
      }

      // Audit success
      AuditHelper.onAuditExecuteSuccess ("participant-information", aParticipantID.getURIEncoded ());
    }
    catch (final RuntimeException ex)
    {
      if (LOGGER.isDebugEnabled ())
        LOGGER.debug ("Participant Information Error", ex);

      new InternalErrorBuilder ().setRequestScope (aRequestScope)
                                 .setDisplayLocale (aDisplayLocale)
                                 .setThrowable (ex)
                                 .handle ();
      aNodeList.addChild (error (div ("Error querying participant information.")).addChild (BootstrapTechnicalUI.getTechnicalDetailsNode (ex,
                                                                                                                                          aDisplayLocale)));

      // Audit failure
      AuditHelper.onAuditExecuteFailure ("participant-information",
                                         sParticipantIDUriEncoded,
                                         ex.getClass (),
                                         ex.getMessage ());
    }

    aNodeList.addChild (new HCHR ());
  }

  @Override
  protected void fillContent (@NonNull final WebPageExecutionContext aWPEC)
  {
    final IRequestWebScopeWithoutResponse aRequestScope = aWPEC.getRequestScope ();
    final HCNodeList aNodeList = aWPEC.getNodeList ();
    final ISMLConfigurationManager aSMLConfigurationMgr = PhotonPeppolMetaManager.getSMLConfigurationMgr ();
    final FormErrorList aFormErrors = new FormErrorList ();
    final boolean bShowInput = true;

    String sParticipantIDScheme = DEFAULT_ID_SCHEME;
    String sParticipantIDValue = null;
    boolean bQueryBusinessCard = PeppolUITypes.DEFAULT_QUERY_BUSINESS_CARD;
    boolean bShowTime = PeppolUITypes.DEFAULT_SHOW_TIME;
    boolean bXSDValidation = PeppolUITypes.DEFAULT_XSD_VALIDATION;
    boolean bVerifySignatures = PeppolUITypes.DEFAULT_VERIFY_SIGNATURES;
    if (aWPEC.hasAction (CPageParam.ACTION_PERFORM))
    {
      // Validate fields
      sParticipantIDScheme = StringHelper.trim (aWPEC.params ().getAsString (FIELD_ID_SCHEME));
      sParticipantIDValue = StringHelper.trim (aWPEC.params ().getAsString (FIELD_ID_VALUE));
      final String sSMLID = StringHelper.trim (aWPEC.params ().getAsString (FIELD_SML));
      final ISMLConfiguration aSMLConfiguration = aSMLConfigurationMgr.getSMLConfigurationfID (sSMLID);
      final boolean bSMLAutoDetect = ISMLConfigurationManager.ID_AUTO_DETECT.equals (sSMLID);
      bQueryBusinessCard = aWPEC.params ().isCheckBoxCheckedNoHiddenField (PARAM_QUERY_BUSINESS_CARD);
      bShowTime = aWPEC.params ().isCheckBoxCheckedNoHiddenField (PARAM_SHOW_TIME);
      bXSDValidation = aWPEC.params ().isCheckBoxCheckedNoHiddenField (PARAM_XSD_VALIDATION);
      bVerifySignatures = aWPEC.params ().isCheckBoxCheckedNoHiddenField (PARAM_VERIFY_SIGNATURES);
      final IIdentifierFactory aIF = aSMLConfiguration != null ? aSMLConfiguration.getSMPIdentifierType ()
                                                                                  .getIdentifierFactory ()
                                                               : SimpleIdentifierFactory.INSTANCE;

      // Legacy URL params?
      if (aWPEC.params ().containsKey ("idscheme") && aWPEC.params ().containsKey ("idvalue"))
      {
        sParticipantIDScheme = DEFAULT_ID_SCHEME;
        sParticipantIDValue = StringHelper.trim (aWPEC.params ().getAsString ("idscheme")) +
                              ":" +
                              StringHelper.trim (aWPEC.params ().getAsString ("idvalue"));
      }

      if (StringHelper.isEmpty (sParticipantIDScheme))
        aFormErrors.addFieldError (FIELD_ID_SCHEME, "Please provide an identifier scheme");
      else
        if (!aIF.isParticipantIdentifierSchemeValid (sParticipantIDScheme))
          aFormErrors.addFieldError (FIELD_ID_SCHEME,
                                     "The participant identifier scheme '" + sParticipantIDScheme + "' is not valid!");

      if (StringHelper.isEmpty (sParticipantIDValue))
        aFormErrors.addFieldError (FIELD_ID_VALUE, "Please provide an identifier value");
      else
        if (!aIF.isParticipantIdentifierValueValid (sParticipantIDScheme, sParticipantIDValue))
          aFormErrors.addFieldError (FIELD_ID_VALUE,
                                     "The participant identifier value '" + sParticipantIDValue + "' is not valid!");

      if (aSMLConfiguration == null && !bSMLAutoDetect)
        aFormErrors.addFieldError (FIELD_SML, "A valid SML must be selected!");

      if (aFormErrors.isEmpty ())
      {
        _queryParticipant (aWPEC,
                           sParticipantIDScheme,
                           sParticipantIDValue,
                           aSMLConfiguration,
                           bSMLAutoDetect,
                           bQueryBusinessCard,
                           bShowTime,
                           bXSDValidation,
                           bVerifySignatures);
      }
    }

    if (bShowInput)
    {
      if (m_aBeforeFormCallback != null)
        aNodeList.addChild (m_aBeforeFormCallback.getNode (aWPEC));

      final BootstrapForm aForm = aNodeList.addAndReturnChild (getUIHandler ().createFormSelf (aWPEC)
                                                                              .setMethod (EHCFormMethod.GET)
                                                                              .setLeft (BootstrapGridSpec.builder ()
                                                                                                         .sm (12)
                                                                                                         .lg (3)
                                                                                                         .xl (2)
                                                                                                         .build ()));
      aForm.addChild (info ().addChildren (div ("Show all processes, document types and endpoints of a participant."),
                                           div ("You may want to try scheme ").addChild (code (DEFAULT_ID_SCHEME))
                                                                              .addChild (" and value ")
                                                                              .addChild (code ("9915:test"))
                                                                              .addChild (" on ")
                                                                              .addChild (code ("SMK"))
                                                                              .addChild (" as an example.")));
      aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("Identifier scheme")
                                                   .setCtrl (new HCEdit (new RequestField (FIELD_ID_SCHEME,
                                                                                           sParticipantIDScheme)).setPlaceholder ("Identifier scheme"))
                                                   .setHelpText (div ("The most common identifier scheme is ").addChild (code (DEFAULT_ID_SCHEME)))
                                                   .setErrorList (aFormErrors.getListOfField (FIELD_ID_SCHEME)));
      {
        final String sHelpFieldID = GlobalIDFactory.getNewStringID ();
        final JSParam aSuccessParam = new JSParam ("val");
        final JQueryInvocation aOnChange = new JQueryAjaxBuilder ().url (AJAX_FIND_PI_SCHEME.getInvocationURI (aRequestScope))
                                                                   .method (EHttpMethod.POST)
                                                                   .data (new JSAssocArray ().add (FIELD_ID_VALUE,
                                                                                                   JQuery.nameAttrRef (FIELD_ID_VALUE)
                                                                                                         .val ()))
                                                                   .success (new JSAnonymousFunction (aSuccessParam,
                                                                                                      JQuery.idRef (sHelpFieldID)
                                                                                                            .show ()
                                                                                                            .val (aSuccessParam)))
                                                                   .error (true ? null
                                                                                : new JSAnonymousFunction (new CommonsArrayList <> (new JSParam ("jqXHR"),
                                                                                                                                    new JSParam ("textStatus"),
                                                                                                                                    new JSParam ("errorThrown")),
                                                                                                           JSHtml.consoleLog (JSExpr.lit ("AJAX error occurred: ")
                                                                                                                                    .plus (JSExpr.ref ("textStatus"))
                                                                                                                                    .plus (" - Error thrown: ")
                                                                                                                                    .plus (JSExpr.ref ("errorThrown")))))
                                                                   .build ();
        // Override global error handler - hack to avoid pop up if interrupted
        aForm.addChild (new HCScriptInline (JQuery.jQueryDocument ().off ("ajaxError")));

        final RequestField aRF = new RequestField (FIELD_ID_VALUE, sParticipantIDValue);
        aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("Identifier value")
                                                     .setCtrl (new HCEdit (aRF).setPlaceholder ("Identifier value")
                                                                               .addEventHandler (EJSEvent.CHANGE,
                                                                                                 aOnChange),
                                                               new HCEdit ().setValue (getSchemeHelpText (aRF.getRequestValue ()))
                                                                            .setReadOnly (true)
                                                                            .setHidden (getSchemeHelpText (aRF.getRequestValue ()).isEmpty ())
                                                                            .setID (sHelpFieldID))
                                                     .setHelpText (div ("The identifier value must look like ").addChild (code ("9915:test")))
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_ID_VALUE)));
      }

      aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("SML to use")
                                                   .setCtrl (new SMLConfigurationSelect (new RequestField (FIELD_SML,
                                                                                                           ISMLConfigurationManager.ID_AUTO_DETECT),
                                                                                         true))
                                                   .setErrorList (aFormErrors.getListOfField (FIELD_SML)));
      aForm.addFormGroup (new BootstrapFormGroup ().setLabel ("Query Business Card?")
                                                   .setCtrl (new HCCheckBox (new RequestFieldBoolean (PARAM_QUERY_BUSINESS_CARD,
                                                                                                      bQueryBusinessCard)).setValue ("yes")
                                                                                                                          .setEmitHiddenField (false))
                                                   .setErrorList (aFormErrors.getListOfField (PARAM_QUERY_BUSINESS_CARD)));
      aForm.addFormGroup (new BootstrapFormGroup ().setLabel ("Show query duration?")
                                                   .setCtrl (new HCCheckBox (new RequestFieldBoolean (PARAM_SHOW_TIME,
                                                                                                      bShowTime)).setValue ("yes")
                                                                                                                 .setEmitHiddenField (false))
                                                   .setErrorList (aFormErrors.getListOfField (PARAM_SHOW_TIME)));
      aForm.addFormGroup (new BootstrapFormGroup ().setLabel ("Enable XML Schema validation of responses?")
                                                   .setCtrl (new HCCheckBox (new RequestFieldBoolean (PARAM_XSD_VALIDATION,
                                                                                                      bXSDValidation)).setValue ("yes")
                                                                                                                      .setEmitHiddenField (false))
                                                   .setErrorList (aFormErrors.getListOfField (PARAM_XSD_VALIDATION)));
      aForm.addFormGroup (new BootstrapFormGroup ().setLabel ("Verify signatures of SMP responses?")
                                                   .setCtrl (new HCCheckBox (new RequestFieldBoolean (PARAM_VERIFY_SIGNATURES,
                                                                                                      bVerifySignatures)).setValue ("yes")
                                                                                                                         .setEmitHiddenField (false))
                                                   .setErrorList (aFormErrors.getListOfField (PARAM_VERIFY_SIGNATURES)));

      final BootstrapButtonToolbar aToolbar = aForm.addAndReturnChild (new BootstrapButtonToolbar (aWPEC));
      aToolbar.addHiddenField (CPageParam.PARAM_ACTION, CPageParam.ACTION_PERFORM);
      aToolbar.addSubmitButton ("Show details");

      if (m_aAfterFormCallback != null)
        aNodeList.addChild (m_aAfterFormCallback.getNode (aWPEC));
    }
  }
}
