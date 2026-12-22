# peppol-shared-ui

<!-- ph-badge-start -->
[![Sonatype Central](https://maven-badges.sml.io/sonatype-central/com.helger.peppol.ui/peppol-shared-ui-parent-pom/badge.svg)](https://maven-badges.sml.io/sonatype-central/com.helger.peppol.ui/peppol-shared-ui-parent-pom/)
[![javadoc](https://javadoc.io/badge2/com.helger.peppol.ui/peppol-ui-types/javadoc.svg)](https://javadoc.io/doc/com.helger.peppol.ui/peppol-ui-types)

> If this project saved you some time or made your day a little easier, a star would mean a lot — it helps others find it too.
<!-- ph-badge-end -->

Shared UI components for Peppol related websites like peppol.helger.com
This includes primarily UI and web application related components.

peppol-shared-ui is part of my Peppol solution stack. See https://github.com/phax/peppol for other components and libraries in that area.

As the UI framework used is proprietory (ph-oton) and the users are limited and the version is pre 1.0 I decided to not to spend too much effort in documenting all the detailed changes. Expect this to start after 1.0.

This project consists of the following modules, in dependency order:
* `peppol-shared-ui-bom` - the Bill of Materials (BOM) with the managed versions of all artifacts of this project (since v0.11.4)
* `peppol-ui-types` - general UI related data types
* `peppol-ui` - general UI related help classes etc.
* `peppol-shared-api` - a set of commonly provided APIs around Peppol
* `peppol-shared-ui` - more advanced UI elements like pages etc.
* `peppol-shared-as4` - shared UI components related to AS4 message transmission
* `peppol-shared-validation` - shared UI components related to document validation

All modules require at least Java 17, except `peppol-shared-ui` and `peppol-shared-validation`, which require at least Java 21 (since v0.12.1).

# Maven usage

Use the following code in your `dependencyManagement` section to use it as a BOM:

```xml
<dependency>
  <groupId>com.helger.peppol.ui</groupId>
  <artifactId>peppol-shared-ui-bom</artifactId>
  <version>x.y.z</version>
  <type>pom</type>
  <scope>import</scope>
</dependency>
```

Note: prior to v0.11.4 there was no dedicated BOM and `peppol-shared-ui-parent-pom` had to be imported instead, which also carries the build configuration of this project.

# News and Noteworthy

v0.12.2 - work in progress
* `PagePublicToolsParticipantInformation` has the new callbacks `setBeforeFormCallback` and `setAfterFormCallback` (interface `IWebPageNodeCallback`) to add custom content directly before and after the input form

v0.12.1 - 2026-12-20
* All modules except `peppol-shared-ui` and `peppol-shared-validation` require only Java 17 again.
  `peppol-shared-ui` and `peppol-shared-validation` still require at least Java 21
* Updated to ph-commons 12.9.4
* Updated to phive 13.0.3
* Updated to phive-rules 5.1.4
* Values from requests and SMP responses are escaped with `LogEscapeHelper` before they are logged, so that they cannot forge log entries
* `AbstractAPIExecutor` is now self-typed (`AbstractAPIExecutor <IMPLTYPE>`), so `setRateLimitEnabled` returns the concrete class. Subclasses should add their own class as the type parameter
* `SharedUIHelper.setApplicationName` is now thread-safe
* All classes declare their thread-safety contract (`@Immutable`, `@ThreadSafe` or `@NotThreadSafe`)
* `IFeedbackCallbackInfo`, `IFeedbackCallbackWarn` and `IFeedbackCallbackError` now extend the marker interface `ICallback`
* `ISMPClientCreationCallback` and `ISMPExtensionsCallback` now extend the marker interface `ICallback`

v0.12.0 - 2026-12-14
* Requires at least Java 21
* Requires at least ph-commons 12.9.2
* Added the new class `CPeppolSharedUiVersion` in `peppol-ui-types` with the constants `BUILD_VERSION` and `BUILD_TIMESTAMP`, read from the build-time generated `peppol-shared-ui-version.properties`
* Replaced the unmaintained `ratelimitj-inmemory` (and its transitive dependencies `reactor-core`, `reactive-streams` and `expiringmap`) with the new own class `SlidingWindowRateLimiter` (interface `IRateLimiter`) in `peppol-shared-api`.
  See [issue #3](https://github.com/phax/peppol-shared-ui/issues/3)
  * The limiting is now a real sliding window - previously the window was fixed, so up to twice the limit could pass at a window border
  * The configured REST API limit duration may now be 1 second (previously at least 2 seconds were needed)
  * Incompatible: the type of `AbstractAPIExecutor.m_aRequestRateLimiter` changed to `IRateLimiter`.
    Projects using `ratelimitj` classes transitively need to add the dependency themselves or migrate

v0.11.4 - 2026-11-15
* Added the new module `peppol-shared-ui-bom` as a Maven BOM (Bill of Materials) for all peppol-shared-ui artifacts.
  Use it instead of `peppol-shared-ui-parent-pom` when importing the managed versions
* Importing the dedicated BOMs of the dependencies instead of their parent POMs

v0.11.3 - 2026-11-05
* Fixed the nice name resolution of PINT exact match document types when the mapping is read from an XML file (e.g. in phoss SMP)
* Added `NiceNameManager.getPintResolvedNiceNameEntry` to resolve PINT wildcard document types without changing the name
* The Participant information page shows non-sensitive details of the SMP (version, SMP ID, SML and Peppol Directory integration), if it is a phoss SMP with the status API enabled
* Added `PeppolAPIHelper.retrievePhossSMPStatus` to read the `/smp-status/` JSON of a phoss SMP

v0.11.2 - 2026-10-26
* Updated to phase4 4.8.2

v0.11.1 - 2026-09-28
* The test sources are no longer published to Maven Central.
  They contained the two large sample invoices used by `ValidateLargeFilesFuncTest`
* Updated to peppol-commons 13.1.0

v0.11.0 - 2026-09-23
* Updated to peppol-commons 13.0.0

v0.10.3 - 2026-09-23
* Updated to ph-oton-bootstrap5 0.9.5

v0.10.2 - 2026-09-04
* Updated to ph-oton 10.5.0

v0.10.1 - 2026-08-31
* Participant Information page now shows a "danger" badge, if a value read from the SMP contains leading and/or trailing whitespace characters

v0.10.0 - 2026-08-19
* Updated to Bootstrap 5

v0.9.19 - 2026-08-03
* Using ph-web 10.4.3 and phive-rules 4.5.0

v0.9.18 - 2026-07-25
* Using ph-oton 10.3.0 and ph-oton-icon 1.0.1

v0.9.17 - 2026-07-24
* Dependency updates

v0.9.16 - 2026-05-19
* Dependency updates

v0.9.15 - 2026-05-18
* Dependency updates
* Made sure the Peppol G2 certificates are no longer usable

v0.9.14 - 2026-03-20
* Dependency updates
* Showing redirect target URL in SMP exception handler if possible
* Predefined Peppol SML lookups use Peppol SML instead of EC SML (via peppol-commons 12.4.0)

v0.9.13 - 2026-03-03
* Dependency updates
* Improved IP address detection when running behind a proxy

v0.9.12 - 2026-02-13
* Extracted API support methods into reusable components

v0.9.11 - 2026-01-23
* Updated to peppol-commons 12.3.7
* Showing the DNS NAPTR URL for Peppol also if participant was not found
* Showing a warning in the Participant Information UI if the SMP base URL differs from the per document type base URL

v0.9.10 - 2025-12-29
* Updated to peppol-commons 12.3.4
* Belgium Participant Check was improved with syntax check and multi check possibility
* Updated to eDEC Code Lists v9.5
* Renamed `IMiniCallback*` to `IFeedbackCallback*`

v0.9.9 - 2025-12-14
* Misc small improvements

v0.9.8 - 2025-12-06
* Added HR eRacun validation
* Improved error handling in SMP query APIs
* Unified API handling for shared usage
* Improvements in participant information UI
    * Showing SMP signing certificate details
    * Collapsing document type overview list be default
    * Made Certificate details UI collapsible and showing owner more clearly

v0.9.7 - 2025-11-16
* Updated to ph-commons 12.1.0
* Using JSpecify annotations

v0.9.6 - 2025-11-14
* Updated to peppol-commons 12.1.3 fixing an issue with determining document types from SMP responses

v0.9.5 - 2025-11-07
* Allowing a more fine grained rate limit configuration for the Validation API

v0.9.4 - 2025-11-07
* Allowing a more fine grained rate limit configuration for the REST API

v0.9.3 - 2025-11-04
* Removed the `https` requirement for Peppol SMP URLs in production
* Removed the possibility to query with CNAME

v0.9.2 - 2025-10-29
* Updated to peppol-commons 12.1.0
* The SML URL suffixes to manage SMPs and Participants are now editable (required for HR)

v0.9.1 - 2025-10-28
* Removed the hardcoded "Peppol " prefix before Document Type code list entries 

v0.9.0 - 2025-10-20
* Initial release

---

My personal [Coding Styleguide](https://github.com/phax/meta/blob/master/CodingStyleguide.md) |
It is appreciated if you star the GitHub project if you like it.
