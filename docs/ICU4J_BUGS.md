# ICU4J bug tracker

Track ICU4J problems discovered while porting ICU4K, preserve independent
reproductions, and prepare reports for upstream. The examples below use ICU4J
alone. Reproduced behavior is distinguished from an accepted upstream defect.

## Baseline and verification

- Local verification: entries 001–004 on 2026-10-15; entry 005 on 2026-10-16.
- Entries 008 and 009 were independently reproduced on 2026-10-17 against the same binary.
- Artifact: `com.ibm.icu:icu4j:78.3`; reported ICU version: `78.3.0.0`.
- Binary SHA-256: `e962c1758d9659ea1e1fbab99c58683f654d304e1126ace19aaabfe39e0edb25`.
- Environment: macOS arm64, OpenJDK `25.0.4+9-LTS`.
- Source inspection: [published 78.3 source JAR](https://repo.maven.apache.org/maven2/com/ibm/icu/icu4j/78.3/icu4j-78.3-sources.jar).
- Port baseline: `unicode-org/icu`, `release-78.3`, commit
  `21d1eb0f306e1141c10931e914dfc038c06121da`, as recorded in [PORTING.md](PORTING.md).

The original five Java examples (001–005) were run locally against the binary above. Current ICU
releases and upstream HEAD still need checking. Duplicate searches and upstream
submission are pending; no upstream acceptance is implied. Owners are unassigned.

Save each Java block under its class name, then run it in a separate JVM:

```sh
curl -fL https://repo.maven.apache.org/maven2/com/ibm/icu/icu4j/78.3/icu4j-78.3.jar -o /tmp/icu4j-78.3.jar
java --class-path /tmp/icu4j-78.3.jar RegionOverrideRepro.java
java --class-path /tmp/icu4j-78.3.jar CurrencyMapRepro.java
java -Dcom.ibm.icu.impl.breakiter.useMLPhraseBreaking=false --class-path /tmp/icu4j-78.3.jar CjkPhraseRepro.java
java --class-path /tmp/icu4j-78.3.jar CurrencyNullCacheRepro.java
java --class-path /tmp/icu4j-78.3.jar GregorianCutoverRepro.java
```

The examples change process defaults or cached data; use disposable processes.
Deprecation warnings in the region example concern ICU internal diagnostic APIs.
Its measurement-system lookup and the map/CJK examples exercise stable public APIs.

## Tracking overview

Priority is local triage priority, not an upstream severity assignment.

| ID | Problem | Assessment | Priority | Upstream issue |
| --- | --- | --- | --- | --- |
| [ICU4J-001](#icu4j-001-region-overrides-depend-on-the-host-locale) | Turkish/Azeri host locale changes region overrides and measurement systems | Reproduced defect | High | Not submitted |
| [ICU4J-002](#icu4j-002-currency-maps-violate-the-unmodifiable-contract) | Currency parsing maps are mutable despite their API contract | Reproduced contract violation | Medium | Not submitted |
| [ICU4J-003](#icu4j-003-cjk-phrase-breaking-fails-with-a-nonzero-text-begin-index) | CJK phrase breaking throws on a valid bounded iterator | Reproduced defect | High | Not submitted |
| [ICU4J-004](#icu4j-004-a-null-currency-code-poisons-the-formatting-cache) | A null currency lookup breaks subsequent valid lookups | Reproduced behavior; contract review pending | Low | Not submitted |
| [ICU4J-005](#icu4j-005-setting-the-existing-gregorian-cutover-changes-historical-dates) | Setting the existing Gregorian cutover changes historical dates | Reproduced defect | Medium | Not submitted |
| [ICU4J-006](#icu4j-006-calendarcache-negative-key-probing-can-loop-forever) | A negative CalendarCache key can make collision probing loop forever | Reproduced defect | High | Not submitted |
| [ICU4J-007](#icu4j-007-cloneasthawed-unfreezes-the-original-pattern-generator) | DateTimePatternGenerator.cloneAsThawed unfreezes its receiver | Reproduced defect | Medium | Not submitted |
| [ICU4J-008](#icu4j-008-standalone-abbreviated-leap-pattern-overwrites-format) | Standalone abbreviated leap-month customization overwrites the format pattern | Reproduced defect | Medium | Not submitted |
| [ICU4J-009](#icu4j-009-javatimezone-clone-retains-the-original-calendar-zone) | JavaTimeZone clone offset queries retain the original wrapped zone | Reproduced behavior; contract review pending | Medium | Not submitted |
| [ICU4J-010](#icu4j-010-chronolocaldatetime-conversion-recurses-without-an-overload) | ChronoLocalDateTime conversion recurses indefinitely | Reproduced defect | High | Not submitted |
| [ICU4J-011](#icu4j-011-charsetmatch-loops-at-the-stream-length-limit) | CharsetMatch loops when stream decoding reaches the requested limit | Reproduced defect | High | Not submitted |
| [ICU4J-012](#icu4j-012-rangedaterule-repeats-a-range-and-inverts-membership) | RangeDateRule repeats a range and inverts membership | Reproduced defect | High | Not submitted |
| [ICU4J-013](#icu4j-013-preference-copies-share-mutable-format-arrays) | Changing a thawed copy changes the original frozen preferences | Reproduced defect | Medium | Not submitted |
| [ICU4J-014](#icu4j-014-duration-formatting-changes-the-input-period) | Formatting seconds with milliseconds mutates the period | Reproduced defect | Medium | Not submitted |
| [ICU4J-015](#icu4j-015-positive-durations-become-past) | One-or-two unit periods lose their direction | Reproduced defect | Medium | Not submitted |
| [ICU4J-016](#icu4j-016-zero-limits-do-not-reset) | Period builder retains cleared limits | Reproduced defect | Medium | Not submitted |
| [ICU4J-017](#icu4j-017-subsecond-xml-durations-disappear) | A fractional first XML seconds field is treated as zero | Reproduced defect | Medium | Not submitted |
| [ICU4J-018](#icu4j-018-unicodemap-ignores-string-keys-in-equality) | Different string entries compare equal with different hashes | Reproduced defect | Medium | Not submitted |
| [ICU4J-019](#icu4j-019-unicodemap-can-mutate-after-freezing) | setMissing bypasses the frozen flag | Reproduced defect | Medium | Not submitted |
| [ICU4J-020](#icu4j-020-unicodemapiterator-loses-string-values) | Iterator does not load the value of a string entry | Reproduced defect | Medium | Not submitted |
| [ICU4J-021](#icu4j-021-unicodemap-export-requires-a-string-key) | Exporting a map with only code points throws | Reproduced defect | Medium | Not submitted |
| [ICU4J-022](#icu4j-022-empty-first-resource-line-throws) | ResourceReader checks the first character of an empty line | Reproduced defect | Medium | Not submitted |
| [ICU4J-023](#icu4j-023-leading-escape-in-a-token-stays-literal) | TokenIterator skips decoding the first unquoted character | Reproduced defect | Medium | Not submitted |
| [ICU4J-024](#icu4j-024-generic-name-patterns-damage-the-parent-and-search-trie) | Setting a generic zone name pattern mutates frozen names and prevents further lookups | Reproduced defect | Medium | Not submitted |

## ICU4J 001 Region overrides depend on the host locale

Suggested upstream title: **Region override handling uses the default Java locale
and ignores valid Indonesian overrides under Turkish and Azeri defaults**.

**Trigger and impact.** With `en@rg=idzzzz`, changing only the Java default locale
from root to `tr-TR` or `az-AZ` changes the resolved region from Indonesia to the
United States. The public `LocaleData.getMeasurementSystem` consequently returns
US measurements instead of SI. Direct validation of ASCII `ID` also throws an
array bounds exception under those defaults.

**Expected.** The explicit Indonesian region override resolves to `ID` and SI
under every host locale. Validation of `ID` succeeds without an exception.

```java
import com.ibm.icu.util.LocaleData;
import com.ibm.icu.util.ULocale;
import java.util.Locale;

public class RegionOverrideRepro {
    public static void main(String[] args) {
        for (String tag : new String[]{"und", "tr-TR", "az-AZ"}) {
            Locale.setDefault(Locale.forLanguageTag(tag));
            var locale = new ULocale("en@rg=idzzzz");
            System.out.println(tag + " region="
                + ULocale.getRegionForSupplementalData(locale, true)
                + " SI=" + (LocaleData.getMeasurementSystem(locale)
                    == LocaleData.MeasurementSystem.SI));
            try {
                System.out.println("ID valid=" + new ULocale.RegionValidateMap().isSet("ID"));
            } catch (ArrayIndexOutOfBoundsException e) {
                System.out.println(e.getClass().getSimpleName());
            }
        }
    }
}
```

Observed output on 78.3:

```text
und region=ID SI=true
ID valid=true
tr-TR region=US SI=false
ArrayIndexOutOfBoundsException
az-AZ region=US SI=false
ArrayIndexOutOfBoundsException
```

**Source finding.** In `com/ibm/icu/util/ULocale.java`, `getRegionFromKey` uses
default-locale `toUpperCase()`, and `RegionValidateMap.value` uses default-locale
`toLowerCase()`. Turkish/Azeri casing introduces non-ASCII dotted/dotless I.
An override can be rejected before validation; direct validation can compute an
index outside the region bitset. Locale-independent ASCII casing is a possible
fix direction for both sites.

**Existing evidence.**
[LocaleDataOracleTest.regionValidationMaskAndHostCaseMatchSource](../src/jvmTest/kotlin/io/github/heapy/icu4k/util/LocaleDataOracleTest.kt)
compares root, Turkish and Azeri defaults, including the region mask and `rg`
selection. [Porting notes](PORTING.md#common-localedata-and-supplemental-region-selection)
record the retained behavior.

**Before filing.** Check current releases/HEAD and duplicates. Include both the
public measurement-system symptom and the internal validator diagnostic in one
report, since they share the locale-sensitive casing cause.

## ICU4J 002 Currency maps violate the unmodifiable contract

Suggested upstream title: **CurrencyDisplayNames symbolMap and nameMap return
mutable cached maps despite the unmodifiable API contract**.

**Trigger and impact.** A caller can insert entries into both returned maps.
Later calls observe the mutation, including through another factory lookup in
the reproduced case. Callers can therefore alter cached currency parsing data.

**Expected.** Both maps reject mutation with `UnsupportedOperationException`,
as required by the `CurrencyDisplayNames.symbolMap` and `nameMap` Javadoc in the
78.3 source JAR.

```java
import com.ibm.icu.text.CurrencyDisplayNames;
import com.ibm.icu.util.ULocale;

public class CurrencyMapRepro {
    public static void main(String[] args) {
        var names = CurrencyDisplayNames.getInstance(ULocale.ENGLISH);
        names.symbolMap().put("custom", "ZZZ");
        names.nameMap().put("custom", "ZZZ");
        var again = CurrencyDisplayNames.getInstance(ULocale.ENGLISH);
        System.out.println("symbol=" + again.symbolMap().get("custom"));
        System.out.println("name=" + again.nameMap().get("custom"));
    }
}
```

Observed output on 78.3:

```text
symbol=ZZZ
name=ZZZ
```

**Source finding.** In `com/ibm/icu/impl/ICUCurrencyDisplayInfoProvider.java`,
`ICUCurrencyDisplayInfo.symbolMap` and `nameMap` return maps from cached
`ParsingData` directly. An unmodifiable view or immutable cached representation
is a possible fix direction. The cache uses a soft reference; this observation
does not establish that mutations survive garbage collection indefinitely.

**Existing evidence.**
[CurrencyDisplayNamesOracleTest.nullCacheKeysAndMutableMapsMatch](../src/jvmTest/kotlin/io/github/heapy/icu4k/text/CurrencyDisplayNamesOracleTest.kt)
tests mutation of the symbol map and internal unit patterns. The Java example
above independently covers both public maps. Internal unit-pattern mutability
is outside this report's documented public contract.

**Before filing.** Check current releases/HEAD, current Javadoc and duplicates.
Attach the two public map cases and the 78.3 Javadoc contract.

## ICU4J 003 CJK phrase breaking fails with a nonzero text begin index

Suggested upstream title: **Japanese phrase line breaking throws for a valid
StringCharacterIterator with a nonzero begin index**.

**Trigger and impact.** Japanese phrase line breaking receives a character
iterator over the valid range `[1, 4)` of `A日本語`. The first `next()` call throws
instead of returning the next boundary. The failure is reachable through the
public factory, without reflection or direct calls to implementation classes.

**Expected.** Navigation respects the iterator's begin/end bounds and returns
valid boundaries or `BreakIterator.DONE` without an invalid-code-point exception.

```java
import com.ibm.icu.text.BreakIterator;
import com.ibm.icu.util.ULocale;
import java.text.StringCharacterIterator;

public class CjkPhraseRepro {
    public static void main(String[] args) {
        var iterator = BreakIterator.getLineInstance(new ULocale("ja@lw=phrase"));
        iterator.setText(new StringCharacterIterator("A日本語", 1, 4, 1));
        iterator.first();
        System.out.println(iterator.next());
    }
}
```

Run with the ML phrase-breaking property set to `false`, as in the shared command
above. Observed exception on 78.3:

```text
java.lang.IllegalArgumentException: Invalid code point U+7FFFFFFF
    at com.ibm.icu.text.UnicodeSet.contains(UnicodeSet.java:1780)
    at com.ibm.icu.impl.breakiter.CjkBreakEngine.divideUpDictionaryRange(CjkBreakEngine.java:302)
```

**Source finding.** In `com/ibm/icu/impl/breakiter/CjkBreakEngine.java`, the
phrase-boundary punctuation check tests `pos > 0` before calling `previous32`.
At a nonzero iterator begin index, there is no preceding character in the iterator.
`previous32` returns `DONE32` (`0x7fffffff`), which is passed to `UnicodeSet.contains`.
A guard against the iterator's begin index or the sentinel is a possible fix
direction; boundary semantics need a regression test.

**Existing evidence.**
[RuleBasedBreakIteratorOracleTest.publicNavigationStatusesTextOwnershipAndCloningMatchOriginal](../src/jvmTest/kotlin/io/github/heapy/icu4k/text/RuleBasedBreakIteratorOracleTest.kt)
covers bounded iterators and exception/state parity. The
[porting notes](PORTING.md) explicitly describe the nonzero-begin CJK punctuation
failure. The reduced Java example above establishes public API reachability.

**Before filing.** Check current releases/HEAD and duplicates. Attach the exact
locale, text, iterator bounds, JVM property and stack trace. Check ML-enabled
behavior separately before extending the report to that path.

## ICU4J 004 A null currency code poisons the formatting cache

Suggested upstream title: **CurrencyDisplayNames accepts a null code then throws
on a subsequent valid currency lookup**.

**Assessment.** The state-dependent behavior is reproduced, but `null` is not a
documented three-letter ISO code. Keep this as a robustness candidate until the
upstream invalid-input contract is established.

**Trigger and impact.** On a fresh English display-name instance, `getName(null)`
returns `null`. The subsequent `getName("USD")` throws `NullPointerException`.
The bad cache entry also makes a repeated null lookup fail.

**Expected proposal.** Reject null consistently before changing the cache, or
handle it without breaking later valid calls. Upstream must decide which behavior
matches the API contract.

```java
import com.ibm.icu.text.CurrencyDisplayNames;
import com.ibm.icu.util.ULocale;

public class CurrencyNullCacheRepro {
    public static void main(String[] args) {
        var names = CurrencyDisplayNames.getInstance(ULocale.ENGLISH);
        System.out.println("first=" + names.getName(null));
        System.out.println("USD=" + names.getName("USD"));
    }
}
```

Observed on 78.3: prints `first=null`, then throws:

```text
java.lang.NullPointerException: Cannot invoke "String.equals(Object)" because "result.isoCode" is null
```

**Source finding.** `ICUCurrencyDisplayInfo.fetchFormattingData` caches a
`FormattingData` whose `isoCode` can be null. A later lookup dereferences that
cached key when comparing it with the next requested code. The variant/plural
caches have similar comparisons; verify each API separately before adding it to
the report.

**Existing evidence.**
[CurrencyDisplayNamesOracleTest.nullCacheKeysAndMutableMapsMatch](../src/jvmTest/kotlin/io/github/heapy/icu4k/text/CurrencyDisplayNamesOracleTest.kt)
compares sequences of null/null/USD calls for several caches. The Java example
above isolates formatting-cache poisoning through the public API.

**Before filing.** Establish the null-input contract, check current releases/HEAD
and duplicates, then decide whether to file separately or discard as unsupported
input. Do not present this as a confirmed public contract violation yet.

## ICU4J 005 Setting the existing Gregorian cutover changes historical dates

**Suggested title.** GregorianCalendar.setGregorianChange uses an epoch day as a Julian day.

**Status.** Reproduced locally against ICU4J 78.3 on 2026-10-16, OpenJDK
25.0.4+9-LTS, macOS arm64. Local priority: medium. Owner unassigned. No report
submitted; current releases, upstream HEAD and duplicate searches remain pending.

**Trigger and impact.** Calling `setGregorianChange(getGregorianChange())`
should retain the calendar's cutover. After clearing cached fields and setting
the same instant, the calendar instead reports a different historical date.
For the default transition, Julian October 4, 1582 becomes Gregorian October 14.
The expected result is October 4 both times, since neither the cutover date nor
the instant changes.

Save as `GregorianCutoverRepro.java` and run with the command above:

```java
import com.ibm.icu.util.GregorianCalendar;
import com.ibm.icu.util.TimeZone;
import com.ibm.icu.util.ULocale;

public class GregorianCutoverRepro {
    public static void main(String[] args) {
        GregorianCalendar cal = new GregorianCalendar(
            TimeZone.getTimeZone("Etc/GMT"), ULocale.US);
        long instant = -12219379200000L;
        cal.setTimeInMillis(instant);
        print("before", cal);
        cal.setGregorianChange(cal.getGregorianChange());
        cal.clear();
        cal.setTimeInMillis(instant);
        print("after", cal);
    }
    private static void print(String label, GregorianCalendar cal) {
        System.out.println(label + ": " + cal.get(GregorianCalendar.YEAR) + "-" +
            (cal.get(GregorianCalendar.MONTH) + 1) + "-" +
            cal.get(GregorianCalendar.DAY_OF_MONTH));
    }
}
```

Actual output:

```text
before: 1582-10-4
after: 1582-10-14
```

**Source finding.** In the pinned GregorianCalendar.java, the default
`cutoverJulianDay` is 2299161. The setter replaces it with
`floorDivide(gregorianCutover, ONE_DAY)` without adding `EPOCH_JULIAN_DAY`.
For the default cutover it becomes -141427. `handleComputeFields` subsequently
compares an absolute Julian day against this epoch-day value. A possible fix
direction is to include the epoch-to-Julian-day offset, with corresponding
boundary and non-UTC-zone tests. This is source analysis, not an upstream verdict.

**ICU4K evidence.** `GregorianCalendarCoreOracleTest` compares original and common
field calculations before/after cutover updates, including the original cutover
value, extreme values and multiple calendar states. `GregorianCalendarCoreTest`
has an explicit regression for October 4 becoming October 14 after the setter.
The port preserves ICU4J 78.3 behavior pending a baseline compatibility decision.

## ICU4J 006 CalendarCache negative-key probing can loop forever

**Suggested title.** CalendarCache.hash2 can produce a zero probe step modulo the table size.

**Status.** Reproduced locally against ICU4J 78.3 on 2026-10-16, OpenJDK
25.0.4+9-LTS, macOS arm64. Local priority: high. Owner unassigned. No report
submitted; current releases, upstream HEAD and duplicate searches remain pending.

**Trigger and impact.** In a new cache, store key 59 and then query absent key -2.
The lookup never returns. A calendar using negative-year cache keys can encounter
this when a conflicting slot is occupied; negative keys alone do not always hang.
An absent key should return `CalendarCache.EMPTY`.

Save as `CalendarCacheProbe.java` and run in a child process with a timeout:

```java
import com.ibm.icu.impl.CalendarCache;

public class CalendarCacheProbe {
    public static void main(String[] args) {
        CalendarCache cache = new CalendarCache();
        cache.put(59, 123);
        System.out.println("before get(-2)");
        System.out.println(cache.get(-2));
        System.out.println("after get(-2)");
    }
}
```

Observed output was only `before get(-2)`. The local source-launch process was
terminated after exceeding five seconds; it never printed a lookup result or the
after marker. The reproduction uses a fresh cache and no threads.

**Source finding.** The initial table size is 61. Both keys hash to slot 18.
For -2, `hash2` is `61 - 2 - (-2 % 59)`, which equals 61 under Java's signed
remainder. Collision probing repeatedly computes `(18 + 61) % 61 == 18` and
cannot advance. A possible fix direction is to normalize the secondary remainder
so every step is nonzero modulo the table size. This is source analysis, not an
upstream verdict.

**ICU4K evidence and compatibility.** The common CalendarCache retains the source
hashing, replacement counts, sentinel and synchronization. Its JVM oracle compares
complete cache layouts through growth and signed-long probes. Hebrew signed-year
arithmetic is compared with cold caches to isolate it from this source probing
defect. Islamic signed-month tests likewise use separate cold caches: an initial
mixed signed/positive-month oracle run on 2026-10-16 was stopped after a JVM stack
dump confirmed `CalendarCache.findIndex` looping during `rehash`, called by the
source `IslamicCalendar.trueMonthStart`. The hanging lookup is deliberately kept
out of in-process test execution.
No behavior change is applied without a separate baseline compatibility decision.

## ICU4J 007 cloneAsThawed unfreezes the original pattern generator

**Suggested title.** DateTimePatternGenerator.cloneAsThawed mutates the receiver's frozen flag.

**Status.** Reproduced locally against pinned ICU4J 78.3 on 2026-10-16,
OpenJDK 25.0.4+9-LTS, macOS arm64. Local priority: medium. No report submitted;
current releases, upstream HEAD and duplicate searches remain pending.

**Trigger.** Freeze a generator, call cloneAsThawed, then inspect the original:

```java
import com.ibm.icu.text.DateTimePatternGenerator;

public class GeneratorThawProbe {
    public static void main(String[] args) {
        DateTimePatternGenerator original = DateTimePatternGenerator.getEmptyInstance().freeze();
        DateTimePatternGenerator copy = original.cloneAsThawed();
        System.out.println(original.isFrozen()); // false
        System.out.println(copy.isFrozen());     // false
    }
}
```

**Impact and source evidence.** A caller can clone a frozen/shared generator and
unexpectedly make the original modifiable. The source method assigns
`frozen = false` on `this` after obtaining `result = this.clone()`; clone itself
already returns an unfrozen copy. The receiver mutation conflicts with obtaining
a thawed copy while retaining the original frozen instance. This is a pinned
source reproduction, not a claim about current upstream versions.

**ICU4K compatibility.** The internal generator core retains this receiver-side
mutation. JVM and common tests explicitly verify both frozen flags and clone
aliases. A behavior fix requires a separate compatibility decision.

## ICU4J 008 Standalone abbreviated leap pattern overwrites format

Suggested upstream title: **DateFormatSymbols uses the format slot for standalone
abbreviated leap-month patterns**.

**Status.** Reproduced on ICU4J 78.3, macOS arm64 and OpenJDK 25.0.4+9-LTS on
2026-10-17. Local priority: medium. Owner unassigned; not submitted. Latest
release/HEAD verification and duplicate search remain pending.

**Standalone reproduction.** Save as `StandaloneLeapPatternRepro.java` and run
`java --class-path /tmp/icu4j-78.3.jar StandaloneLeapPatternRepro.java`:

```java
import com.ibm.icu.text.DateFormatSymbols;
import com.ibm.icu.util.ULocale;

public class StandaloneLeapPatternRepro {
    public static void main(String[] args) {
        DateFormatSymbols symbols = new DateFormatSymbols(new ULocale("zh@calendar=chinese"));
        symbols.setLeapMonthPattern("format", DateFormatSymbols.FORMAT, DateFormatSymbols.ABBREVIATED);
        symbols.setLeapMonthPattern("standalone", DateFormatSymbols.STANDALONE, DateFormatSymbols.ABBREVIATED);
        System.out.println("format=" + symbols.getLeapMonthPattern(DateFormatSymbols.FORMAT, DateFormatSymbols.ABBREVIATED));
        System.out.println("standalone=" + symbols.getLeapMonthPattern(DateFormatSymbols.STANDALONE, DateFormatSymbols.ABBREVIATED));
    }
}
```

Actual output is `format=standalone` and `standalone=standalone`; the FORMAT
pattern should retain `format`. Both getter and setter select
DT_LEAP_MONTH_PATTERN_FORMAT_ABBREV (slot 1) for STANDALONE/ABBREVIATED, leaving
the initialized standalone slot 4 unreachable through these methods. The
standalone getter's SHORT fallback also selects slot 1. A possible fix is to use
DT_LEAP_MONTH_PATTERN_STANDALONE_ABBREV for those standalone branches.

**ICU4K compatibility.** Keep slot 1 for the pinned baseline. JVM context/width
oracles and common tests cover the cross-context overwrite and untouched slot 4.
An upstream correction needs a separate port compatibility decision.

## ICU4J 009 JavaTimeZone clone retains the original calendar zone

Suggested upstream title: **JavaTimeZone.cloneAsThawed binds the cloned calendar
to the original JDK timezone**.

**Status.** Independently reproduced against ICU4J 78.3 on 2026-10-17, OpenJDK
25.0.4+9-LTS, macOS 26.6.2 arm64. Local priority: medium. Owner unassigned;
not submitted. Clone-independence contract review, latest release/HEAD verification
and duplicate search remain pending.

**Standalone reproduction.** Save as `JavaTimeZoneCloneRepro.java` and run
`java --class-path /tmp/icu4j-78.3.jar JavaTimeZoneCloneRepro.java`:

```java
import com.ibm.icu.impl.JavaTimeZone;
public class JavaTimeZoneCloneRepro {
    public static void main(String[] args) {
        JavaTimeZone original = new JavaTimeZone(new java.util.SimpleTimeZone(0, "private"), null);
        JavaTimeZone copy = original.cloneAsThawed();
        original.setRawOffset(3600000);
        int[] offsets = new int[2];
        copy.getOffset(0L, false, offsets);
        System.out.println("clone.rawOffset=" + copy.getRawOffset());
        System.out.println("clone.offsetAtEpoch=" + (offsets[0] + offsets[1]));
    }
}
```

Actual output is `clone.rawOffset=0` and `clone.offsetAtEpoch=3600000`. For a
fixed-offset clone, both queries would be expected to remain at zero after
mutating only the original. The cloned wrapper has an independent `javatz`, but
`cloneAsThawed` constructs its new `javacal` with the receiver's `javatz` instead
of the cloned wrapper's field. Field-based offsets and `getRawOffset` use the
cloned JDK zone while date/local offset queries use the original zone. A possible
fix is to construct the new calendar with `tz.javatz`.

**ICU4K compatibility.** Preserve the original-zone binding for the pinned
baseline. `TimeZoneFactoryOracleTest.jdkCloneCalendarBindingMatchesSourceAfterMutation`
compares both wrappers after mutations to the original and clone. No upstream
report has been sent; a correction needs a separate compatibility decision.

## ICU4J 010 ChronoLocalDateTime conversion recurses without an overload

Pinned ICU4J 78.3 `JavaTimeConverters.temporalToCalendar(Temporal)` recognizes
`ChronoLocalDateTime<?>` and calls `temporalToCalendar` with that cast, but the
class only defines a `LocalDateTime` overload. Overload resolution selects the
same Temporal method again. A JapaneseDate (or another non-ISO chronology) at a
LocalTime reaches this branch and exhausts the stack. ISO LocalDateTime is
handled by an earlier branch.

Minimal Java trigger:

```java
com.ibm.icu.impl.JavaTimeConverters.temporalToCalendar(
    java.time.chrono.JapaneseDate.of(2024, 2, 29)
        .atTime(java.time.LocalTime.NOON));
```

`DateFormatBaseOracleTest.sourceChronoDateTimeRecursionIsPreservedInIsolatedVms`
runs the pinned source and port in separate `-Xss256k` JVMs. Each child explicitly
catches StackOverflowError and reports it; the parent test process does not
swallow VM failures. Confirmed on JDK 25.0.4+9-LTS, macOS 26.6.2, 2026-10-17.
The port preserves the source branch pending an upstream compatibility decision.
Current release/HEAD reproduction, duplicate search and upstream submission have
not been performed; no issue has been posted.

## ICU4J 011 CharsetMatch loops at the stream length limit

Reproduced with ICU4J 78.3 and OpenJDK 25.0.5.1 on macOS arm64, 2026-12-26.
The stream branch of `CharsetMatch.getString(int)` reads zero characters once
the remaining allowance is zero. The reader returns zero and the loop repeats
at lines 98–100. The API documents a positive limit as a truncation point
and nonpositive limits as unlimited. Array input ignores the limit.

Run this example in a separate JVM. The daemon thread bounds the reproduction.
The observed output was `running=true` with the thread in `CharsetMatch.getString`.

```java
import com.ibm.icu.text.CharsetDetector;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

public class CharsetLimitRepro {
    public static void main(String[] args) throws Exception {
        byte[] text = "こんにちは".getBytes(StandardCharsets.UTF_8);
        var match = new CharsetDetector().setText(new ByteArrayInputStream(text)).detect();
        var task = Thread.ofPlatform().daemon().start(() -> {
            try { System.out.println(match.getString(1)); }
            catch (Exception e) { throw new RuntimeException(e); }
        });
        task.join(1000);
        System.out.println("running=" + task.isAlive());
        for (var frame : task.getStackTrace()) System.out.println(frame);
    }
}
```

ICU4K stops at the documented limit. `CharsetDetectorTest` covers positive,
zero and negative limits and checks that the reader closes its source.

## ICU4J 012 RangeDateRule repeats a range and inverts membership

Reproduced with ICU4J 78.3 and OpenJDK 25.0.5.1 on macOS arm64, 2026-12-26.
In `RangeDateRule.firstBetween`, the loop reads `rangeAt(index + 1)` without
advancing `index`. A second rule with no match can be called indefinitely.
The guard below throws after two visits. The separate `isBetween` query
returns true for an empty range because the source tests for a null result.

```java
import com.ibm.icu.util.*;
import java.util.Date;

public class RangeRuleRepro {
    static int visits;
    public static void main(String[] args) {
        var ranges = new RangeDateRule();
        ranges.add(new Date(0), null);
        ranges.add(new Date(10), new SimpleDateRule(0, 1) {
            public Date firstBetween(Date a, Date b) {
                if (++visits > 2) throw new IllegalStateException("repeated range");
                return null;
            }
        });
        try { ranges.firstBetween(new Date(0), new Date(20)); }
        catch (IllegalStateException e) { System.out.println(e.getMessage()); }
        var empty = new RangeDateRule();
        System.out.println("empty=" + empty.isBetween(new Date(0), new Date(20)));
    }
}
```

Observed output was `repeated range` followed by `empty=true`.
ICU4K visits each effective range once, limits queries to its active interval,
and returns true when an occurrence exists. `DateRuleTest` covers transitions,
empty ranges and a query spanning disabled rules.

## ICU4J 013 Preference copies share mutable format arrays

Reproduced with ICU4J 78.3 and OpenJDK 25.0.5.1 on macOS arm64, 2026-12-26.
`GlobalizationPreferences.cloneAsThawed()` calls `super.clone()` and clears
the frozen flag. The copy retains the original number, date and break iterator
arrays. Replacing an entry through the copy changes the frozen instance.

```java
import com.ibm.icu.util.GlobalizationPreferences;
import com.ibm.icu.util.ULocale;
import com.ibm.icu.text.NumberFormat;

public class PreferencesCopyRepro {
    public static void main(String[] args) {
        var original = new GlobalizationPreferences()
            .setNumberFormat(0, NumberFormat.getNumberInstance(ULocale.US)).freeze();
        var copy = original.cloneAsThawed();
        System.out.println(original.getNumberFormat(0).format(1.5));
        copy.setNumberFormat(0, NumberFormat.getPercentInstance(ULocale.US));
        System.out.println(original.getNumberFormat(0).format(1.5));
    }
}
```

The original prints `1.5` then `150%`. Both calls should produce `1.5`.
ICU4K copies the mutable slots and clones service objects on access.
`GlobalizationPreferencesTest.frozenOverridesDoNotShareMutableSlotsWithCopies`
checks all three sets of overrides.

## ICU4J 014 Duration formatting changes the input period

Reproduced with ICU4J 78.3 and OpenJDK 25.0.5.1 on macOS arm64, 2026-12-26.
`BasicPeriodFormatter` merges milliseconds into the seconds slot of the
original count array. Later calls see the increased value and add the same
milliseconds again.

```java
import com.ibm.icu.impl.duration.*;

public class PeriodFormatRepro {
    public static void main(String[] args) {
        var formatter = BasicPeriodFormatterFactory.getDefault()
            .setLocale("ja").setDisplayPastFuture(false).getFormatter();
        var period = Period.at(1, TimeUnit.SECOND).and(250, TimeUnit.MILLISECOND);
        System.out.println(formatter.format(period));
        System.out.println(formatter.format(period));
        System.out.println(period.getCount(TimeUnit.SECOND));
    }
}
```

The two calls print `1.250秒` and `1.500秒`. The stored count becomes `1.5`.
ICU4K merges units into a local copy. The test
`PeriodFormatterTest.millisecondFoldingDoesNotMutateThePeriod` checks both
formatted output and stored counts.

## ICU4J 015 Positive durations become past

Reproduced with ICU4J 78.3 and OpenJDK 25.0.5.1 on macOS arm64, 2026-12-26.
`OneOrTwoUnitBuilder` returns `Period.at` without applying the direction when the leading count reaches two. The same positive duration is in the future with `SingleUnitBuilder`.

```java
import com.ibm.icu.impl.duration.BasicPeriodFormatterService;
var factory = BasicPeriodFormatterService.getInstance().newPeriodBuilderFactory();
System.out.println(factory.getOneOrTwoUnitBuilder().create(7200000).isInFuture()); // false
```

Apply `inPast(inPast)` in both paths. ICU4K applies the direction once after construction. See `PeriodBuilderTest.positiveDurationsStayInTheFutureForAllMagnitudes`.

## ICU4J 016 Zero limits do not reset

Reproduced with ICU4J 78.3 and OpenJDK 25.0.5.1 on macOS arm64, 2026-12-26.
`PeriodBuilderFactory` documents that zero restores the default. Both setters compare the argument with its scaled value instead of comparing the stored limit with that value.

```java
import com.ibm.icu.impl.duration.*;
var f = BasicPeriodFormatterService.getInstance().newPeriodBuilderFactory();
f.setAvailableUnitRange(TimeUnit.SECOND, TimeUnit.HOUR);
f.setMaxLimit(1).setMaxLimit(0);
f.setMinLimit(1).setMinLimit(0);
System.out.println(f.getSingleUnitBuilder().create(7200000).isMoreThan()); // true
System.out.println(f.getFixedUnitBuilder(TimeUnit.SECOND).create(500).isLessThan()); // true
```

Both calls should print `false`. ICU4K replaces the stored limits. See `PeriodBuilderTest.limitsAreStrictCanBeClearedAndHandleLargeDurations`.

## ICU4J 017 Subsecond XML durations disappear

Reproduced with ICU4J 78.3 and OpenJDK 25.0.5.1 on macOS arm64, 2026-12-26.
`BasicDurationFormat` skips leading fields when `Number.intValue()` returns zero. This also skips positive decimal values below one second.

```java
import com.ibm.icu.text.DurationFormat;
import com.ibm.icu.util.ULocale;
import javax.xml.datatype.DatatypeFactory;
var format = DurationFormat.getInstance(ULocale.ENGLISH);
var xml = DatatypeFactory.newInstance();
System.out.println(format.format(xml.newDuration("PT0.5S"))); // less than 1 millisecond from now
System.out.println(format.format(xml.newDuration("PT1.5S"))); // 1 second and 500 milliseconds
```

Check the fractional part before discarding the field. ICU4K renders `PT0.5S` as `500 milliseconds` in English. See `DurationFormatTest.xmlFieldsAndFractionalSeconds` and `DurationFormatOracleTest.javaXmlAndLongInputsAcrossResourceLocales`.

## ICU4J 018 UnicodeMap ignores string keys in equality

Reproduced with ICU4J 78.3 and OpenJDK 25.0.5.1 on macOS arm64, 2026-12-26.
`UnicodeMap.equals` compares only code point runs. Its hash includes string entries, violating the equality contract.

```java
import com.ibm.icu.impl.UnicodeMap;
var a = new UnicodeMap<String>().put("xy", "x");
var b = new UnicodeMap<String>().put("xy", "y");
System.out.println(a.equals(b)); // true
System.out.println(a.hashCode() == b.hashCode()); // false
```

Compare the string tables as well as ranges and treat empty and absent tables alike. See `UnicodeMapTest.frozenMapsAndCopiesIncludeStrings`.

## ICU4J 019 UnicodeMap can mutate after freezing

Reproduced with ICU4J 78.3 and OpenJDK 25.0.5.1 on macOS arm64, 2026-12-26.
`setMissing` writes directly into the run array when the requested value is new.

```java
import com.ibm.icu.impl.UnicodeMap;
var a = new UnicodeMap<String>().put("xy", "x").freeze();
a.setMissing("z");
System.out.println(a.get(1)); // z
```

Check the frozen flag before modifying any part of the map. ICU4K rejects this call with `UnsupportedOperationException`. See `UnicodeMapTest.frozenMapsAndCopiesIncludeStrings`.

## ICU4J 020 UnicodeMapIterator loses string values

Reproduced with ICU4J 78.3 and OpenJDK 25.0.5.1 on macOS arm64, 2026-12-26.
Both iteration methods assign the string field and leave the previous value in place.

```java
import com.ibm.icu.impl.*;
var map = new UnicodeMap<String>().put("xy", "y");
var it = new UnicodeMapIterator<String>(map);
it.next();
System.out.println(it.getString() + " " + it.value); // xy null
```

Look up the value whenever the iterator advances to a string. See `UnicodeMapTest.separateStringKeysAndMixedIteration`.

## ICU4J 021 UnicodeMap export requires a string key

Reproduced with ICU4J 78.3 and OpenJDK 25.0.5.1 on macOS arm64, 2026-12-26.
`putAllInto` calls `map.putAll(stringMap)` even when the optional table has never been initialized.

```java
import com.ibm.icu.impl.UnicodeMap;
var map = new UnicodeMap<String>().put(10, "x");
map.putAllInto(new java.util.HashMap<>()); // NullPointerException
```

Copy the optional table only when present. ICU4K exports strings and code points in a single traversal. See `UnicodeMapTest.frozenMapsAndCopiesIncludeStrings`.

## ICU4J 022 Empty first resource line throws

Reproduced with ICU4J 78.3 and OpenJDK 25.0.5.1 on macOS arm64, 2026-12-26.
`readLine` checks for byte-order marks on the first line before checking its length.

```java
import com.ibm.icu.impl.data.ResourceReader;
import java.io.ByteArrayInputStream;
var reader = new ResourceReader(new ByteArrayInputStream("\nexample".getBytes()), "sample", "UTF-8");
reader.readLine(); // StringIndexOutOfBoundsException
```

Return an empty string for a blank line. ICU4K checks `firstOrNull()` before removing a marker. See `ResourceReaderTest.firstBlankLineSplitCrLfAndReset`.

## ICU4J 023 Leading escape in a token stays literal

Reproduced with ICU4J 78.3 and OpenJDK 25.0.5.1 on macOS arm64, 2026-12-26.
`nextToken` appends the first unquoted character before entering the escape-processing loop.

```java
import com.ibm.icu.impl.data.*;
import java.io.ByteArrayInputStream;
var bytes = "\\u0041 x\\u0041".getBytes();
var it = new TokenIterator(new ResourceReader(new ByteArrayInputStream(bytes), "sample", "UTF-8"));
System.out.println(it.next() + " " + it.next()); // \u0041 xA
```

Process the first unquoted character in the same loop. ICU4K returns `A` and `xA`. See `ResourceReaderTest.quotedTokensLeadingEscapesAndErrors`.

## ICU4J 024 Generic name patterns damage the parent and search trie

Reproduced with ICU4J 78.3 and OpenJDK 25.0.5.1 on macOS arm64, 2026-12-26.
Run with `-Duser.timezone=UTC` so the constructor does not pre-load the two test zones. The clone shares an array of compiled patterns with the frozen parent. Setting a pattern also clears the search trie without creating a replacement.

```java
import com.ibm.icu.impl.TimeZoneGenericNames;
import com.ibm.icu.util.ULocale;

class GenericNamePatternRepro {
    public static void main(String[] args) {
        var names = new TimeZoneGenericNames(ULocale.US, null);
        names.getGenericLocationName("America/Los_Angeles");
        var copy = names.freeze().cloneAsThawed();
        copy.setFormatPattern(TimeZoneGenericNames.Pattern.REGION_FORMAT, "X{0}");
        System.out.println(names.getGenericLocationName("Europe/London"));
        System.out.println(copy.getGenericLocationName("Europe/Paris"));
    }
}
```

The frozen object prints `XUnited Kingdom` and the copy throws `NullPointerException` in `getGenericLocationName` at line 265. ICU4K copies template strings on thaw, validates a replacement before changing state and rebuilds the search trie. `TimeZoneGenericNamesTest` checks both names and prefix matches.

## Upstream handoff

Use stable local IDs when updating entries. Track each issue through
`Observed` → `Reproduced` → `Ready to report` → `Reported` → `Accepted` →
`Fixed upstream` → `Verified fixed`. Record `Duplicate` or `Rejected` with the
upstream link and reason when appropriate. Candidates need contract review before
moving to `Ready to report`.

Before marking an entry ready:

- [ ] Assign an owner and record the verification date and exact ICU/JDK/OS versions.
- [ ] Run its standalone example against the current release and, where practical,
  upstream HEAD; record results for each version.
- [ ] Search upstream issues and changes; record search date, terms and relevant links.
- [ ] Confirm expected behavior against the applicable API contract or boundary rules.
- [ ] Attach the English title, minimal example, command, actual output, expected
  behavior, impact and source analysis to the report draft.

After submission, add the issue URL and submission date to the entry and overview.
Record any upstream verdict, PR/commit, first fixed release and verification run.
Preserve the original reproduction when a later version fixes the problem.

## ICU4K compatibility

Entries 001–010 describe behavior preserved by the existing oracle tests.
This tracker does not change ICU4K behavior. An upstream fix requires a separate
decision about the port's baseline, intended behavior and regression tests.

## New entry template

Copy this structure for further findings:

```text
ID: ICU4J-NNN
Suggested upstream title:
Assessment and status:
Local priority:
Owner:
First affected version observed:
Last verification date and ICU/JDK/OS versions:
Trigger and user impact:
Expected behavior and contract:
Minimal standalone Java reproduction and command:
Actual output or stack trace:
Source finding and possible fix direction:
Existing ICU4K evidence:
Current release and HEAD results:
Duplicate search date, terms and links:
Upstream issue URL and submission date:
Upstream verdict, fix PR/commit and first fixed release:
Verification of the fixed version:
ICU4K compatibility decision:
```
