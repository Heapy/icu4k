// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2016, International Business Machines Corporation and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.lang

import io.github.heapy.icu4k.impl.IllegalIcuArgumentException
import io.github.heapy.icu4k.impl.UPropertyAliases
import io.github.heapy.icu4k.impl.CaseMapImpl
import io.github.heapy.icu4k.impl.UCaseProps
import io.github.heapy.icu4k.impl.UCharacterProperty
import io.github.heapy.icu4k.impl.UBiDiProps
import io.github.heapy.icu4k.text.UTF16
import io.github.heapy.icu4k.text.BreakIterator
import io.github.heapy.icu4k.text.CaseMap
import io.github.heapy.icu4k.util.ULocale
import io.github.heapy.icu4k.util.VersionInfo
import io.github.heapy.icu4k.util.RangeValueIterator
import io.github.heapy.icu4k.impl.Trie2
import io.github.heapy.icu4k.impl.number.javaCompatibleDoubleString

/**
 * Unicode character operations backed by pinned ICU data on every target.
 * Category/numeric/bidi operations, simple case mappings and full case folding
 * and locale-sensitive string casing use the common case-mapping engine.
 * Remaining API coverage is tracked in the porting notes.
 */
class UCharacter private constructor() {
    /** Block identity is stable. Lookup by name uses the long UCD block name with loose punctuation. */
    class UnicodeBlock private constructor(private val label: String, private val id: Int) {
        fun getID(): Int = id
        override fun toString(): String = label

        companion object {
            const val INVALID_CODE_ID = -1
            const val BASIC_LATIN_ID = 1
            const val LATIN_1_SUPPLEMENT_ID = 2
            const val LATIN_EXTENDED_A_ID = 3
            const val LATIN_EXTENDED_B_ID = 4
            const val IPA_EXTENSIONS_ID = 5
            const val SPACING_MODIFIER_LETTERS_ID = 6
            const val COMBINING_DIACRITICAL_MARKS_ID = 7
            const val GREEK_ID = 8
            const val CYRILLIC_ID = 9
            const val ARMENIAN_ID = 10
            const val HEBREW_ID = 11
            const val ARABIC_ID = 12
            const val SYRIAC_ID = 13
            const val THAANA_ID = 14
            const val DEVANAGARI_ID = 15
            const val BENGALI_ID = 16
            const val GURMUKHI_ID = 17
            const val GUJARATI_ID = 18
            const val ORIYA_ID = 19
            const val TAMIL_ID = 20
            const val TELUGU_ID = 21
            const val KANNADA_ID = 22
            const val MALAYALAM_ID = 23
            const val SINHALA_ID = 24
            const val THAI_ID = 25
            const val LAO_ID = 26
            const val TIBETAN_ID = 27
            const val MYANMAR_ID = 28
            const val GEORGIAN_ID = 29
            const val HANGUL_JAMO_ID = 30
            const val ETHIOPIC_ID = 31
            const val CHEROKEE_ID = 32
            const val UNIFIED_CANADIAN_ABORIGINAL_SYLLABICS_ID = 33
            const val OGHAM_ID = 34
            const val RUNIC_ID = 35
            const val KHMER_ID = 36
            const val MONGOLIAN_ID = 37
            const val LATIN_EXTENDED_ADDITIONAL_ID = 38
            const val GREEK_EXTENDED_ID = 39
            const val GENERAL_PUNCTUATION_ID = 40
            const val SUPERSCRIPTS_AND_SUBSCRIPTS_ID = 41
            const val CURRENCY_SYMBOLS_ID = 42
            const val COMBINING_MARKS_FOR_SYMBOLS_ID = 43
            const val LETTERLIKE_SYMBOLS_ID = 44
            const val NUMBER_FORMS_ID = 45
            const val ARROWS_ID = 46
            const val MATHEMATICAL_OPERATORS_ID = 47
            const val MISCELLANEOUS_TECHNICAL_ID = 48
            const val CONTROL_PICTURES_ID = 49
            const val OPTICAL_CHARACTER_RECOGNITION_ID = 50
            const val ENCLOSED_ALPHANUMERICS_ID = 51
            const val BOX_DRAWING_ID = 52
            const val BLOCK_ELEMENTS_ID = 53
            const val GEOMETRIC_SHAPES_ID = 54
            const val MISCELLANEOUS_SYMBOLS_ID = 55
            const val DINGBATS_ID = 56
            const val BRAILLE_PATTERNS_ID = 57
            const val CJK_RADICALS_SUPPLEMENT_ID = 58
            const val KANGXI_RADICALS_ID = 59
            const val IDEOGRAPHIC_DESCRIPTION_CHARACTERS_ID = 60
            const val CJK_SYMBOLS_AND_PUNCTUATION_ID = 61
            const val HIRAGANA_ID = 62
            const val KATAKANA_ID = 63
            const val BOPOMOFO_ID = 64
            const val HANGUL_COMPATIBILITY_JAMO_ID = 65
            const val KANBUN_ID = 66
            const val BOPOMOFO_EXTENDED_ID = 67
            const val ENCLOSED_CJK_LETTERS_AND_MONTHS_ID = 68
            const val CJK_COMPATIBILITY_ID = 69
            const val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A_ID = 70
            const val CJK_UNIFIED_IDEOGRAPHS_ID = 71
            const val YI_SYLLABLES_ID = 72
            const val YI_RADICALS_ID = 73
            const val HANGUL_SYLLABLES_ID = 74
            const val HIGH_SURROGATES_ID = 75
            const val HIGH_PRIVATE_USE_SURROGATES_ID = 76
            const val LOW_SURROGATES_ID = 77
            const val PRIVATE_USE_AREA_ID = 78
            const val PRIVATE_USE_ID = PRIVATE_USE_AREA_ID
            const val CJK_COMPATIBILITY_IDEOGRAPHS_ID = 79
            const val ALPHABETIC_PRESENTATION_FORMS_ID = 80
            const val ARABIC_PRESENTATION_FORMS_A_ID = 81
            const val COMBINING_HALF_MARKS_ID = 82
            const val CJK_COMPATIBILITY_FORMS_ID = 83
            const val SMALL_FORM_VARIANTS_ID = 84
            const val ARABIC_PRESENTATION_FORMS_B_ID = 85
            const val SPECIALS_ID = 86
            const val HALFWIDTH_AND_FULLWIDTH_FORMS_ID = 87
            const val OLD_ITALIC_ID = 88
            const val GOTHIC_ID = 89
            const val DESERET_ID = 90
            const val BYZANTINE_MUSICAL_SYMBOLS_ID = 91
            const val MUSICAL_SYMBOLS_ID = 92
            const val MATHEMATICAL_ALPHANUMERIC_SYMBOLS_ID = 93
            const val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B_ID = 94
            const val CJK_COMPATIBILITY_IDEOGRAPHS_SUPPLEMENT_ID = 95
            const val TAGS_ID = 96
            const val CYRILLIC_SUPPLEMENTARY_ID = 97
            const val CYRILLIC_SUPPLEMENT_ID = 97
            const val TAGALOG_ID = 98
            const val HANUNOO_ID = 99
            const val BUHID_ID = 100
            const val TAGBANWA_ID = 101
            const val MISCELLANEOUS_MATHEMATICAL_SYMBOLS_A_ID = 102
            const val SUPPLEMENTAL_ARROWS_A_ID = 103
            const val SUPPLEMENTAL_ARROWS_B_ID = 104
            const val MISCELLANEOUS_MATHEMATICAL_SYMBOLS_B_ID = 105
            const val SUPPLEMENTAL_MATHEMATICAL_OPERATORS_ID = 106
            const val KATAKANA_PHONETIC_EXTENSIONS_ID = 107
            const val VARIATION_SELECTORS_ID = 108
            const val SUPPLEMENTARY_PRIVATE_USE_AREA_A_ID = 109
            const val SUPPLEMENTARY_PRIVATE_USE_AREA_B_ID = 110
            const val LIMBU_ID = 111
            const val TAI_LE_ID = 112
            const val KHMER_SYMBOLS_ID = 113
            const val PHONETIC_EXTENSIONS_ID = 114
            const val MISCELLANEOUS_SYMBOLS_AND_ARROWS_ID = 115
            const val YIJING_HEXAGRAM_SYMBOLS_ID = 116
            const val LINEAR_B_SYLLABARY_ID = 117
            const val LINEAR_B_IDEOGRAMS_ID = 118
            const val AEGEAN_NUMBERS_ID = 119
            const val UGARITIC_ID = 120
            const val SHAVIAN_ID = 121
            const val OSMANYA_ID = 122
            const val CYPRIOT_SYLLABARY_ID = 123
            const val TAI_XUAN_JING_SYMBOLS_ID = 124
            const val VARIATION_SELECTORS_SUPPLEMENT_ID = 125
            const val ANCIENT_GREEK_MUSICAL_NOTATION_ID = 126
            const val ANCIENT_GREEK_NUMBERS_ID = 127
            const val ARABIC_SUPPLEMENT_ID = 128
            const val BUGINESE_ID = 129
            const val CJK_STROKES_ID = 130
            const val COMBINING_DIACRITICAL_MARKS_SUPPLEMENT_ID = 131
            const val COPTIC_ID = 132
            const val ETHIOPIC_EXTENDED_ID = 133
            const val ETHIOPIC_SUPPLEMENT_ID = 134
            const val GEORGIAN_SUPPLEMENT_ID = 135
            const val GLAGOLITIC_ID = 136
            const val KHAROSHTHI_ID = 137
            const val MODIFIER_TONE_LETTERS_ID = 138
            const val NEW_TAI_LUE_ID = 139
            const val OLD_PERSIAN_ID = 140
            const val PHONETIC_EXTENSIONS_SUPPLEMENT_ID = 141
            const val SUPPLEMENTAL_PUNCTUATION_ID = 142
            const val SYLOTI_NAGRI_ID = 143
            const val TIFINAGH_ID = 144
            const val VERTICAL_FORMS_ID = 145
            const val NKO_ID = 146
            const val BALINESE_ID = 147
            const val LATIN_EXTENDED_C_ID = 148
            const val LATIN_EXTENDED_D_ID = 149
            const val PHAGS_PA_ID = 150
            const val PHOENICIAN_ID = 151
            const val CUNEIFORM_ID = 152
            const val CUNEIFORM_NUMBERS_AND_PUNCTUATION_ID = 153
            const val COUNTING_ROD_NUMERALS_ID = 154
            const val SUNDANESE_ID = 155
            const val LEPCHA_ID = 156
            const val OL_CHIKI_ID = 157
            const val CYRILLIC_EXTENDED_A_ID = 158
            const val VAI_ID = 159
            const val CYRILLIC_EXTENDED_B_ID = 160
            const val SAURASHTRA_ID = 161
            const val KAYAH_LI_ID = 162
            const val REJANG_ID = 163
            const val CHAM_ID = 164
            const val ANCIENT_SYMBOLS_ID = 165
            const val PHAISTOS_DISC_ID = 166
            const val LYCIAN_ID = 167
            const val CARIAN_ID = 168
            const val LYDIAN_ID = 169
            const val MAHJONG_TILES_ID = 170
            const val DOMINO_TILES_ID = 171
            const val SAMARITAN_ID = 172
            const val UNIFIED_CANADIAN_ABORIGINAL_SYLLABICS_EXTENDED_ID = 173
            const val TAI_THAM_ID = 174
            const val VEDIC_EXTENSIONS_ID = 175
            const val LISU_ID = 176
            const val BAMUM_ID = 177
            const val COMMON_INDIC_NUMBER_FORMS_ID = 178
            const val DEVANAGARI_EXTENDED_ID = 179
            const val HANGUL_JAMO_EXTENDED_A_ID = 180
            const val JAVANESE_ID = 181
            const val MYANMAR_EXTENDED_A_ID = 182
            const val TAI_VIET_ID = 183
            const val MEETEI_MAYEK_ID = 184
            const val HANGUL_JAMO_EXTENDED_B_ID = 185
            const val IMPERIAL_ARAMAIC_ID = 186
            const val OLD_SOUTH_ARABIAN_ID = 187
            const val AVESTAN_ID = 188
            const val INSCRIPTIONAL_PARTHIAN_ID = 189
            const val INSCRIPTIONAL_PAHLAVI_ID = 190
            const val OLD_TURKIC_ID = 191
            const val RUMI_NUMERAL_SYMBOLS_ID = 192
            const val KAITHI_ID = 193
            const val EGYPTIAN_HIEROGLYPHS_ID = 194
            const val ENCLOSED_ALPHANUMERIC_SUPPLEMENT_ID = 195
            const val ENCLOSED_IDEOGRAPHIC_SUPPLEMENT_ID = 196
            const val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_C_ID = 197
            const val MANDAIC_ID = 198
            const val BATAK_ID = 199
            const val ETHIOPIC_EXTENDED_A_ID = 200
            const val BRAHMI_ID = 201
            const val BAMUM_SUPPLEMENT_ID = 202
            const val KANA_SUPPLEMENT_ID = 203
            const val PLAYING_CARDS_ID = 204
            const val MISCELLANEOUS_SYMBOLS_AND_PICTOGRAPHS_ID = 205
            const val EMOTICONS_ID = 206
            const val TRANSPORT_AND_MAP_SYMBOLS_ID = 207
            const val ALCHEMICAL_SYMBOLS_ID = 208
            const val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_D_ID = 209
            const val ARABIC_EXTENDED_A_ID = 210
            const val ARABIC_MATHEMATICAL_ALPHABETIC_SYMBOLS_ID = 211
            const val CHAKMA_ID = 212
            const val MEETEI_MAYEK_EXTENSIONS_ID = 213
            const val MEROITIC_CURSIVE_ID = 214
            const val MEROITIC_HIEROGLYPHS_ID = 215
            const val MIAO_ID = 216
            const val SHARADA_ID = 217
            const val SORA_SOMPENG_ID = 218
            const val SUNDANESE_SUPPLEMENT_ID = 219
            const val TAKRI_ID = 220
            const val BASSA_VAH_ID = 221
            const val CAUCASIAN_ALBANIAN_ID = 222
            const val COPTIC_EPACT_NUMBERS_ID = 223
            const val COMBINING_DIACRITICAL_MARKS_EXTENDED_ID = 224
            const val DUPLOYAN_ID = 225
            const val ELBASAN_ID = 226
            const val GEOMETRIC_SHAPES_EXTENDED_ID = 227
            const val GRANTHA_ID = 228
            const val KHOJKI_ID = 229
            const val KHUDAWADI_ID = 230
            const val LATIN_EXTENDED_E_ID = 231
            const val LINEAR_A_ID = 232
            const val MAHAJANI_ID = 233
            const val MANICHAEAN_ID = 234
            const val MENDE_KIKAKUI_ID = 235
            const val MODI_ID = 236
            const val MRO_ID = 237
            const val MYANMAR_EXTENDED_B_ID = 238
            const val NABATAEAN_ID = 239
            const val OLD_NORTH_ARABIAN_ID = 240
            const val OLD_PERMIC_ID = 241
            const val ORNAMENTAL_DINGBATS_ID = 242
            const val PAHAWH_HMONG_ID = 243
            const val PALMYRENE_ID = 244
            const val PAU_CIN_HAU_ID = 245
            const val PSALTER_PAHLAVI_ID = 246
            const val SHORTHAND_FORMAT_CONTROLS_ID = 247
            const val SIDDHAM_ID = 248
            const val SINHALA_ARCHAIC_NUMBERS_ID = 249
            const val SUPPLEMENTAL_ARROWS_C_ID = 250
            const val TIRHUTA_ID = 251
            const val WARANG_CITI_ID = 252
            const val AHOM_ID = 253
            const val ANATOLIAN_HIEROGLYPHS_ID = 254
            const val CHEROKEE_SUPPLEMENT_ID = 255
            const val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_E_ID = 256
            const val EARLY_DYNASTIC_CUNEIFORM_ID = 257
            const val HATRAN_ID = 258
            const val MULTANI_ID = 259
            const val OLD_HUNGARIAN_ID = 260
            const val SUPPLEMENTAL_SYMBOLS_AND_PICTOGRAPHS_ID = 261
            const val SUTTON_SIGNWRITING_ID = 262
            const val ADLAM_ID = 263
            const val BHAIKSUKI_ID = 264
            const val CYRILLIC_EXTENDED_C_ID = 265
            const val GLAGOLITIC_SUPPLEMENT_ID = 266
            const val IDEOGRAPHIC_SYMBOLS_AND_PUNCTUATION_ID = 267
            const val MARCHEN_ID = 268
            const val MONGOLIAN_SUPPLEMENT_ID = 269
            const val NEWA_ID = 270
            const val OSAGE_ID = 271
            const val TANGUT_ID = 272
            const val TANGUT_COMPONENTS_ID = 273
            const val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_F_ID = 274
            const val KANA_EXTENDED_A_ID = 275
            const val MASARAM_GONDI_ID = 276
            const val NUSHU_ID = 277
            const val SOYOMBO_ID = 278
            const val SYRIAC_SUPPLEMENT_ID = 279
            const val ZANABAZAR_SQUARE_ID = 280
            const val CHESS_SYMBOLS_ID = 281
            const val DOGRA_ID = 282
            const val GEORGIAN_EXTENDED_ID = 283
            const val GUNJALA_GONDI_ID = 284
            const val HANIFI_ROHINGYA_ID = 285
            const val INDIC_SIYAQ_NUMBERS_ID = 286
            const val MAKASAR_ID = 287
            const val MAYAN_NUMERALS_ID = 288
            const val MEDEFAIDRIN_ID = 289
            const val OLD_SOGDIAN_ID = 290
            const val SOGDIAN_ID = 291
            const val EGYPTIAN_HIEROGLYPH_FORMAT_CONTROLS_ID = 292
            const val ELYMAIC_ID = 293
            const val NANDINAGARI_ID = 294
            const val NYIAKENG_PUACHUE_HMONG_ID = 295
            const val OTTOMAN_SIYAQ_NUMBERS_ID = 296
            const val SMALL_KANA_EXTENSION_ID = 297
            const val SYMBOLS_AND_PICTOGRAPHS_EXTENDED_A_ID = 298
            const val TAMIL_SUPPLEMENT_ID = 299
            const val WANCHO_ID = 300
            const val CHORASMIAN_ID = 301
            const val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_G_ID = 302
            const val DIVES_AKURU_ID = 303
            const val KHITAN_SMALL_SCRIPT_ID = 304
            const val LISU_SUPPLEMENT_ID = 305
            const val SYMBOLS_FOR_LEGACY_COMPUTING_ID = 306
            const val TANGUT_SUPPLEMENT_ID = 307
            const val YEZIDI_ID = 308
            const val ARABIC_EXTENDED_B_ID = 309
            const val CYPRO_MINOAN_ID = 310
            const val ETHIOPIC_EXTENDED_B_ID = 311
            const val KANA_EXTENDED_B_ID = 312
            const val LATIN_EXTENDED_F_ID = 313
            const val LATIN_EXTENDED_G_ID = 314
            const val OLD_UYGHUR_ID = 315
            const val TANGSA_ID = 316
            const val TOTO_ID = 317
            const val UNIFIED_CANADIAN_ABORIGINAL_SYLLABICS_EXTENDED_A_ID = 318
            const val VITHKUQI_ID = 319
            const val ZNAMENNY_MUSICAL_NOTATION_ID = 320
            const val ARABIC_EXTENDED_C_ID = 321
            const val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_H_ID = 322
            const val CYRILLIC_EXTENDED_D_ID = 323
            const val DEVANAGARI_EXTENDED_A_ID = 324
            const val KAKTOVIK_NUMERALS_ID = 325
            const val KAWI_ID = 326
            const val NAG_MUNDARI_ID = 327
            const val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_I_ID = 328
            const val EGYPTIAN_HIEROGLYPHS_EXTENDED_A_ID = 329
            const val GARAY_ID = 330
            const val GURUNG_KHEMA_ID = 331
            const val KIRAT_RAI_ID = 332
            const val MYANMAR_EXTENDED_C_ID = 333
            const val OL_ONAL_ID = 334
            const val SUNUWAR_ID = 335
            const val SYMBOLS_FOR_LEGACY_COMPUTING_SUPPLEMENT_ID = 336
            const val TODHRI_ID = 337
            const val TULU_TIGALARI_ID = 338
            const val BERIA_ERFE_ID = 339
            const val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_J_ID = 340
            const val MISCELLANEOUS_SYMBOLS_SUPPLEMENT_ID = 341
            const val SHARADA_SUPPLEMENT_ID = 342
            const val SIDETIC_ID = 343
            const val TAI_YO_ID = 344
            const val TANGUT_COMPONENTS_SUPPLEMENT_ID = 345
            const val TOLONG_SIKI_ID = 346
            @Deprecated("Use getIntPropertyMaxValue or the canonical property name") const val COUNT = 347

            @Suppress("DEPRECATION")
            private val blocks = arrayOfNulls<UnicodeBlock>(COUNT)

            private fun block(name: String, id: Int): UnicodeBlock = UnicodeBlock(name, id).also {
                if (id >= 0) blocks[id] = it
            }

            @kotlin.jvm.JvmField val NO_BLOCK = block("NO_BLOCK", 0)
            @kotlin.jvm.JvmField val BASIC_LATIN = block("BASIC_LATIN", BASIC_LATIN_ID)
            @kotlin.jvm.JvmField val LATIN_1_SUPPLEMENT = block("LATIN_1_SUPPLEMENT", LATIN_1_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val LATIN_EXTENDED_A = block("LATIN_EXTENDED_A", LATIN_EXTENDED_A_ID)
            @kotlin.jvm.JvmField val LATIN_EXTENDED_B = block("LATIN_EXTENDED_B", LATIN_EXTENDED_B_ID)
            @kotlin.jvm.JvmField val IPA_EXTENSIONS = block("IPA_EXTENSIONS", IPA_EXTENSIONS_ID)
            @kotlin.jvm.JvmField val SPACING_MODIFIER_LETTERS = block("SPACING_MODIFIER_LETTERS", SPACING_MODIFIER_LETTERS_ID)
            @kotlin.jvm.JvmField val COMBINING_DIACRITICAL_MARKS = block("COMBINING_DIACRITICAL_MARKS", COMBINING_DIACRITICAL_MARKS_ID)
            @kotlin.jvm.JvmField val GREEK = block("GREEK", GREEK_ID)
            @kotlin.jvm.JvmField val CYRILLIC = block("CYRILLIC", CYRILLIC_ID)
            @kotlin.jvm.JvmField val ARMENIAN = block("ARMENIAN", ARMENIAN_ID)
            @kotlin.jvm.JvmField val HEBREW = block("HEBREW", HEBREW_ID)
            @kotlin.jvm.JvmField val ARABIC = block("ARABIC", ARABIC_ID)
            @kotlin.jvm.JvmField val SYRIAC = block("SYRIAC", SYRIAC_ID)
            @kotlin.jvm.JvmField val THAANA = block("THAANA", THAANA_ID)
            @kotlin.jvm.JvmField val DEVANAGARI = block("DEVANAGARI", DEVANAGARI_ID)
            @kotlin.jvm.JvmField val BENGALI = block("BENGALI", BENGALI_ID)
            @kotlin.jvm.JvmField val GURMUKHI = block("GURMUKHI", GURMUKHI_ID)
            @kotlin.jvm.JvmField val GUJARATI = block("GUJARATI", GUJARATI_ID)
            @kotlin.jvm.JvmField val ORIYA = block("ORIYA", ORIYA_ID)
            @kotlin.jvm.JvmField val TAMIL = block("TAMIL", TAMIL_ID)
            @kotlin.jvm.JvmField val TELUGU = block("TELUGU", TELUGU_ID)
            @kotlin.jvm.JvmField val KANNADA = block("KANNADA", KANNADA_ID)
            @kotlin.jvm.JvmField val MALAYALAM = block("MALAYALAM", MALAYALAM_ID)
            @kotlin.jvm.JvmField val SINHALA = block("SINHALA", SINHALA_ID)
            @kotlin.jvm.JvmField val THAI = block("THAI", THAI_ID)
            @kotlin.jvm.JvmField val LAO = block("LAO", LAO_ID)
            @kotlin.jvm.JvmField val TIBETAN = block("TIBETAN", TIBETAN_ID)
            @kotlin.jvm.JvmField val MYANMAR = block("MYANMAR", MYANMAR_ID)
            @kotlin.jvm.JvmField val GEORGIAN = block("GEORGIAN", GEORGIAN_ID)
            @kotlin.jvm.JvmField val HANGUL_JAMO = block("HANGUL_JAMO", HANGUL_JAMO_ID)
            @kotlin.jvm.JvmField val ETHIOPIC = block("ETHIOPIC", ETHIOPIC_ID)
            @kotlin.jvm.JvmField val CHEROKEE = block("CHEROKEE", CHEROKEE_ID)
            @kotlin.jvm.JvmField val UNIFIED_CANADIAN_ABORIGINAL_SYLLABICS = block("UNIFIED_CANADIAN_ABORIGINAL_SYLLABICS", UNIFIED_CANADIAN_ABORIGINAL_SYLLABICS_ID)
            @kotlin.jvm.JvmField val OGHAM = block("OGHAM", OGHAM_ID)
            @kotlin.jvm.JvmField val RUNIC = block("RUNIC", RUNIC_ID)
            @kotlin.jvm.JvmField val KHMER = block("KHMER", KHMER_ID)
            @kotlin.jvm.JvmField val MONGOLIAN = block("MONGOLIAN", MONGOLIAN_ID)
            @kotlin.jvm.JvmField val LATIN_EXTENDED_ADDITIONAL = block("LATIN_EXTENDED_ADDITIONAL", LATIN_EXTENDED_ADDITIONAL_ID)
            @kotlin.jvm.JvmField val GREEK_EXTENDED = block("GREEK_EXTENDED", GREEK_EXTENDED_ID)
            @kotlin.jvm.JvmField val GENERAL_PUNCTUATION = block("GENERAL_PUNCTUATION", GENERAL_PUNCTUATION_ID)
            @kotlin.jvm.JvmField val SUPERSCRIPTS_AND_SUBSCRIPTS = block("SUPERSCRIPTS_AND_SUBSCRIPTS", SUPERSCRIPTS_AND_SUBSCRIPTS_ID)
            @kotlin.jvm.JvmField val CURRENCY_SYMBOLS = block("CURRENCY_SYMBOLS", CURRENCY_SYMBOLS_ID)
            @kotlin.jvm.JvmField val COMBINING_MARKS_FOR_SYMBOLS = block("COMBINING_MARKS_FOR_SYMBOLS", COMBINING_MARKS_FOR_SYMBOLS_ID)
            @kotlin.jvm.JvmField val LETTERLIKE_SYMBOLS = block("LETTERLIKE_SYMBOLS", LETTERLIKE_SYMBOLS_ID)
            @kotlin.jvm.JvmField val NUMBER_FORMS = block("NUMBER_FORMS", NUMBER_FORMS_ID)
            @kotlin.jvm.JvmField val ARROWS = block("ARROWS", ARROWS_ID)
            @kotlin.jvm.JvmField val MATHEMATICAL_OPERATORS = block("MATHEMATICAL_OPERATORS", MATHEMATICAL_OPERATORS_ID)
            @kotlin.jvm.JvmField val MISCELLANEOUS_TECHNICAL = block("MISCELLANEOUS_TECHNICAL", MISCELLANEOUS_TECHNICAL_ID)
            @kotlin.jvm.JvmField val CONTROL_PICTURES = block("CONTROL_PICTURES", CONTROL_PICTURES_ID)
            @kotlin.jvm.JvmField val OPTICAL_CHARACTER_RECOGNITION = block("OPTICAL_CHARACTER_RECOGNITION", OPTICAL_CHARACTER_RECOGNITION_ID)
            @kotlin.jvm.JvmField val ENCLOSED_ALPHANUMERICS = block("ENCLOSED_ALPHANUMERICS", ENCLOSED_ALPHANUMERICS_ID)
            @kotlin.jvm.JvmField val BOX_DRAWING = block("BOX_DRAWING", BOX_DRAWING_ID)
            @kotlin.jvm.JvmField val BLOCK_ELEMENTS = block("BLOCK_ELEMENTS", BLOCK_ELEMENTS_ID)
            @kotlin.jvm.JvmField val GEOMETRIC_SHAPES = block("GEOMETRIC_SHAPES", GEOMETRIC_SHAPES_ID)
            @kotlin.jvm.JvmField val MISCELLANEOUS_SYMBOLS = block("MISCELLANEOUS_SYMBOLS", MISCELLANEOUS_SYMBOLS_ID)
            @kotlin.jvm.JvmField val DINGBATS = block("DINGBATS", DINGBATS_ID)
            @kotlin.jvm.JvmField val BRAILLE_PATTERNS = block("BRAILLE_PATTERNS", BRAILLE_PATTERNS_ID)
            @kotlin.jvm.JvmField val CJK_RADICALS_SUPPLEMENT = block("CJK_RADICALS_SUPPLEMENT", CJK_RADICALS_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val KANGXI_RADICALS = block("KANGXI_RADICALS", KANGXI_RADICALS_ID)
            @kotlin.jvm.JvmField val IDEOGRAPHIC_DESCRIPTION_CHARACTERS = block("IDEOGRAPHIC_DESCRIPTION_CHARACTERS", IDEOGRAPHIC_DESCRIPTION_CHARACTERS_ID)
            @kotlin.jvm.JvmField val CJK_SYMBOLS_AND_PUNCTUATION = block("CJK_SYMBOLS_AND_PUNCTUATION", CJK_SYMBOLS_AND_PUNCTUATION_ID)
            @kotlin.jvm.JvmField val HIRAGANA = block("HIRAGANA", HIRAGANA_ID)
            @kotlin.jvm.JvmField val KATAKANA = block("KATAKANA", KATAKANA_ID)
            @kotlin.jvm.JvmField val BOPOMOFO = block("BOPOMOFO", BOPOMOFO_ID)
            @kotlin.jvm.JvmField val HANGUL_COMPATIBILITY_JAMO = block("HANGUL_COMPATIBILITY_JAMO", HANGUL_COMPATIBILITY_JAMO_ID)
            @kotlin.jvm.JvmField val KANBUN = block("KANBUN", KANBUN_ID)
            @kotlin.jvm.JvmField val BOPOMOFO_EXTENDED = block("BOPOMOFO_EXTENDED", BOPOMOFO_EXTENDED_ID)
            @kotlin.jvm.JvmField val ENCLOSED_CJK_LETTERS_AND_MONTHS = block("ENCLOSED_CJK_LETTERS_AND_MONTHS", ENCLOSED_CJK_LETTERS_AND_MONTHS_ID)
            @kotlin.jvm.JvmField val CJK_COMPATIBILITY = block("CJK_COMPATIBILITY", CJK_COMPATIBILITY_ID)
            @kotlin.jvm.JvmField val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A = block("CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A", CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A_ID)
            @kotlin.jvm.JvmField val CJK_UNIFIED_IDEOGRAPHS = block("CJK_UNIFIED_IDEOGRAPHS", CJK_UNIFIED_IDEOGRAPHS_ID)
            @kotlin.jvm.JvmField val YI_SYLLABLES = block("YI_SYLLABLES", YI_SYLLABLES_ID)
            @kotlin.jvm.JvmField val YI_RADICALS = block("YI_RADICALS", YI_RADICALS_ID)
            @kotlin.jvm.JvmField val HANGUL_SYLLABLES = block("HANGUL_SYLLABLES", HANGUL_SYLLABLES_ID)
            @kotlin.jvm.JvmField val HIGH_SURROGATES = block("HIGH_SURROGATES", HIGH_SURROGATES_ID)
            @kotlin.jvm.JvmField val HIGH_PRIVATE_USE_SURROGATES = block("HIGH_PRIVATE_USE_SURROGATES", HIGH_PRIVATE_USE_SURROGATES_ID)
            @kotlin.jvm.JvmField val LOW_SURROGATES = block("LOW_SURROGATES", LOW_SURROGATES_ID)
            @kotlin.jvm.JvmField val PRIVATE_USE_AREA = block("PRIVATE_USE_AREA", PRIVATE_USE_AREA_ID)
            @kotlin.jvm.JvmField val PRIVATE_USE = PRIVATE_USE_AREA
            @kotlin.jvm.JvmField val CJK_COMPATIBILITY_IDEOGRAPHS = block("CJK_COMPATIBILITY_IDEOGRAPHS", CJK_COMPATIBILITY_IDEOGRAPHS_ID)
            @kotlin.jvm.JvmField val ALPHABETIC_PRESENTATION_FORMS = block("ALPHABETIC_PRESENTATION_FORMS", ALPHABETIC_PRESENTATION_FORMS_ID)
            @kotlin.jvm.JvmField val ARABIC_PRESENTATION_FORMS_A = block("ARABIC_PRESENTATION_FORMS_A", ARABIC_PRESENTATION_FORMS_A_ID)
            @kotlin.jvm.JvmField val COMBINING_HALF_MARKS = block("COMBINING_HALF_MARKS", COMBINING_HALF_MARKS_ID)
            @kotlin.jvm.JvmField val CJK_COMPATIBILITY_FORMS = block("CJK_COMPATIBILITY_FORMS", CJK_COMPATIBILITY_FORMS_ID)
            @kotlin.jvm.JvmField val SMALL_FORM_VARIANTS = block("SMALL_FORM_VARIANTS", SMALL_FORM_VARIANTS_ID)
            @kotlin.jvm.JvmField val ARABIC_PRESENTATION_FORMS_B = block("ARABIC_PRESENTATION_FORMS_B", ARABIC_PRESENTATION_FORMS_B_ID)
            @kotlin.jvm.JvmField val SPECIALS = block("SPECIALS", SPECIALS_ID)
            @kotlin.jvm.JvmField val HALFWIDTH_AND_FULLWIDTH_FORMS = block("HALFWIDTH_AND_FULLWIDTH_FORMS", HALFWIDTH_AND_FULLWIDTH_FORMS_ID)
            @kotlin.jvm.JvmField val OLD_ITALIC = block("OLD_ITALIC", OLD_ITALIC_ID)
            @kotlin.jvm.JvmField val GOTHIC = block("GOTHIC", GOTHIC_ID)
            @kotlin.jvm.JvmField val DESERET = block("DESERET", DESERET_ID)
            @kotlin.jvm.JvmField val BYZANTINE_MUSICAL_SYMBOLS = block("BYZANTINE_MUSICAL_SYMBOLS", BYZANTINE_MUSICAL_SYMBOLS_ID)
            @kotlin.jvm.JvmField val MUSICAL_SYMBOLS = block("MUSICAL_SYMBOLS", MUSICAL_SYMBOLS_ID)
            @kotlin.jvm.JvmField val MATHEMATICAL_ALPHANUMERIC_SYMBOLS = block("MATHEMATICAL_ALPHANUMERIC_SYMBOLS", MATHEMATICAL_ALPHANUMERIC_SYMBOLS_ID)
            @kotlin.jvm.JvmField val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B = block("CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B", CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B_ID)
            @kotlin.jvm.JvmField val CJK_COMPATIBILITY_IDEOGRAPHS_SUPPLEMENT = block("CJK_COMPATIBILITY_IDEOGRAPHS_SUPPLEMENT", CJK_COMPATIBILITY_IDEOGRAPHS_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val TAGS = block("TAGS", TAGS_ID)
            @kotlin.jvm.JvmField val CYRILLIC_SUPPLEMENTARY = block("CYRILLIC_SUPPLEMENTARY", CYRILLIC_SUPPLEMENTARY_ID)
            @kotlin.jvm.JvmField val CYRILLIC_SUPPLEMENT = block("CYRILLIC_SUPPLEMENT", CYRILLIC_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val TAGALOG = block("TAGALOG", TAGALOG_ID)
            @kotlin.jvm.JvmField val HANUNOO = block("HANUNOO", HANUNOO_ID)
            @kotlin.jvm.JvmField val BUHID = block("BUHID", BUHID_ID)
            @kotlin.jvm.JvmField val TAGBANWA = block("TAGBANWA", TAGBANWA_ID)
            @kotlin.jvm.JvmField val MISCELLANEOUS_MATHEMATICAL_SYMBOLS_A = block("MISCELLANEOUS_MATHEMATICAL_SYMBOLS_A", MISCELLANEOUS_MATHEMATICAL_SYMBOLS_A_ID)
            @kotlin.jvm.JvmField val SUPPLEMENTAL_ARROWS_A = block("SUPPLEMENTAL_ARROWS_A", SUPPLEMENTAL_ARROWS_A_ID)
            @kotlin.jvm.JvmField val SUPPLEMENTAL_ARROWS_B = block("SUPPLEMENTAL_ARROWS_B", SUPPLEMENTAL_ARROWS_B_ID)
            @kotlin.jvm.JvmField val MISCELLANEOUS_MATHEMATICAL_SYMBOLS_B = block("MISCELLANEOUS_MATHEMATICAL_SYMBOLS_B", MISCELLANEOUS_MATHEMATICAL_SYMBOLS_B_ID)
            @kotlin.jvm.JvmField val SUPPLEMENTAL_MATHEMATICAL_OPERATORS = block("SUPPLEMENTAL_MATHEMATICAL_OPERATORS", SUPPLEMENTAL_MATHEMATICAL_OPERATORS_ID)
            @kotlin.jvm.JvmField val KATAKANA_PHONETIC_EXTENSIONS = block("KATAKANA_PHONETIC_EXTENSIONS", KATAKANA_PHONETIC_EXTENSIONS_ID)
            @kotlin.jvm.JvmField val VARIATION_SELECTORS = block("VARIATION_SELECTORS", VARIATION_SELECTORS_ID)
            @kotlin.jvm.JvmField val SUPPLEMENTARY_PRIVATE_USE_AREA_A = block("SUPPLEMENTARY_PRIVATE_USE_AREA_A", SUPPLEMENTARY_PRIVATE_USE_AREA_A_ID)
            @kotlin.jvm.JvmField val SUPPLEMENTARY_PRIVATE_USE_AREA_B = block("SUPPLEMENTARY_PRIVATE_USE_AREA_B", SUPPLEMENTARY_PRIVATE_USE_AREA_B_ID)
            @kotlin.jvm.JvmField val LIMBU = block("LIMBU", LIMBU_ID)
            @kotlin.jvm.JvmField val TAI_LE = block("TAI_LE", TAI_LE_ID)
            @kotlin.jvm.JvmField val KHMER_SYMBOLS = block("KHMER_SYMBOLS", KHMER_SYMBOLS_ID)
            @kotlin.jvm.JvmField val PHONETIC_EXTENSIONS = block("PHONETIC_EXTENSIONS", PHONETIC_EXTENSIONS_ID)
            @kotlin.jvm.JvmField val MISCELLANEOUS_SYMBOLS_AND_ARROWS = block("MISCELLANEOUS_SYMBOLS_AND_ARROWS", MISCELLANEOUS_SYMBOLS_AND_ARROWS_ID)
            @kotlin.jvm.JvmField val YIJING_HEXAGRAM_SYMBOLS = block("YIJING_HEXAGRAM_SYMBOLS", YIJING_HEXAGRAM_SYMBOLS_ID)
            @kotlin.jvm.JvmField val LINEAR_B_SYLLABARY = block("LINEAR_B_SYLLABARY", LINEAR_B_SYLLABARY_ID)
            @kotlin.jvm.JvmField val LINEAR_B_IDEOGRAMS = block("LINEAR_B_IDEOGRAMS", LINEAR_B_IDEOGRAMS_ID)
            @kotlin.jvm.JvmField val AEGEAN_NUMBERS = block("AEGEAN_NUMBERS", AEGEAN_NUMBERS_ID)
            @kotlin.jvm.JvmField val UGARITIC = block("UGARITIC", UGARITIC_ID)
            @kotlin.jvm.JvmField val SHAVIAN = block("SHAVIAN", SHAVIAN_ID)
            @kotlin.jvm.JvmField val OSMANYA = block("OSMANYA", OSMANYA_ID)
            @kotlin.jvm.JvmField val CYPRIOT_SYLLABARY = block("CYPRIOT_SYLLABARY", CYPRIOT_SYLLABARY_ID)
            @kotlin.jvm.JvmField val TAI_XUAN_JING_SYMBOLS = block("TAI_XUAN_JING_SYMBOLS", TAI_XUAN_JING_SYMBOLS_ID)
            @kotlin.jvm.JvmField val VARIATION_SELECTORS_SUPPLEMENT = block("VARIATION_SELECTORS_SUPPLEMENT", VARIATION_SELECTORS_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val ANCIENT_GREEK_MUSICAL_NOTATION = block("ANCIENT_GREEK_MUSICAL_NOTATION", ANCIENT_GREEK_MUSICAL_NOTATION_ID)
            @kotlin.jvm.JvmField val ANCIENT_GREEK_NUMBERS = block("ANCIENT_GREEK_NUMBERS", ANCIENT_GREEK_NUMBERS_ID)
            @kotlin.jvm.JvmField val ARABIC_SUPPLEMENT = block("ARABIC_SUPPLEMENT", ARABIC_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val BUGINESE = block("BUGINESE", BUGINESE_ID)
            @kotlin.jvm.JvmField val CJK_STROKES = block("CJK_STROKES", CJK_STROKES_ID)
            @kotlin.jvm.JvmField val COMBINING_DIACRITICAL_MARKS_SUPPLEMENT = block("COMBINING_DIACRITICAL_MARKS_SUPPLEMENT", COMBINING_DIACRITICAL_MARKS_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val COPTIC = block("COPTIC", COPTIC_ID)
            @kotlin.jvm.JvmField val ETHIOPIC_EXTENDED = block("ETHIOPIC_EXTENDED", ETHIOPIC_EXTENDED_ID)
            @kotlin.jvm.JvmField val ETHIOPIC_SUPPLEMENT = block("ETHIOPIC_SUPPLEMENT", ETHIOPIC_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val GEORGIAN_SUPPLEMENT = block("GEORGIAN_SUPPLEMENT", GEORGIAN_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val GLAGOLITIC = block("GLAGOLITIC", GLAGOLITIC_ID)
            @kotlin.jvm.JvmField val KHAROSHTHI = block("KHAROSHTHI", KHAROSHTHI_ID)
            @kotlin.jvm.JvmField val MODIFIER_TONE_LETTERS = block("MODIFIER_TONE_LETTERS", MODIFIER_TONE_LETTERS_ID)
            @kotlin.jvm.JvmField val NEW_TAI_LUE = block("NEW_TAI_LUE", NEW_TAI_LUE_ID)
            @kotlin.jvm.JvmField val OLD_PERSIAN = block("OLD_PERSIAN", OLD_PERSIAN_ID)
            @kotlin.jvm.JvmField val PHONETIC_EXTENSIONS_SUPPLEMENT = block("PHONETIC_EXTENSIONS_SUPPLEMENT", PHONETIC_EXTENSIONS_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val SUPPLEMENTAL_PUNCTUATION = block("SUPPLEMENTAL_PUNCTUATION", SUPPLEMENTAL_PUNCTUATION_ID)
            @kotlin.jvm.JvmField val SYLOTI_NAGRI = block("SYLOTI_NAGRI", SYLOTI_NAGRI_ID)
            @kotlin.jvm.JvmField val TIFINAGH = block("TIFINAGH", TIFINAGH_ID)
            @kotlin.jvm.JvmField val VERTICAL_FORMS = block("VERTICAL_FORMS", VERTICAL_FORMS_ID)
            @kotlin.jvm.JvmField val NKO = block("NKO", NKO_ID)
            @kotlin.jvm.JvmField val BALINESE = block("BALINESE", BALINESE_ID)
            @kotlin.jvm.JvmField val LATIN_EXTENDED_C = block("LATIN_EXTENDED_C", LATIN_EXTENDED_C_ID)
            @kotlin.jvm.JvmField val LATIN_EXTENDED_D = block("LATIN_EXTENDED_D", LATIN_EXTENDED_D_ID)
            @kotlin.jvm.JvmField val PHAGS_PA = block("PHAGS_PA", PHAGS_PA_ID)
            @kotlin.jvm.JvmField val PHOENICIAN = block("PHOENICIAN", PHOENICIAN_ID)
            @kotlin.jvm.JvmField val CUNEIFORM = block("CUNEIFORM", CUNEIFORM_ID)
            @kotlin.jvm.JvmField val CUNEIFORM_NUMBERS_AND_PUNCTUATION = block("CUNEIFORM_NUMBERS_AND_PUNCTUATION", CUNEIFORM_NUMBERS_AND_PUNCTUATION_ID)
            @kotlin.jvm.JvmField val COUNTING_ROD_NUMERALS = block("COUNTING_ROD_NUMERALS", COUNTING_ROD_NUMERALS_ID)
            @kotlin.jvm.JvmField val SUNDANESE = block("SUNDANESE", SUNDANESE_ID)
            @kotlin.jvm.JvmField val LEPCHA = block("LEPCHA", LEPCHA_ID)
            @kotlin.jvm.JvmField val OL_CHIKI = block("OL_CHIKI", OL_CHIKI_ID)
            @kotlin.jvm.JvmField val CYRILLIC_EXTENDED_A = block("CYRILLIC_EXTENDED_A", CYRILLIC_EXTENDED_A_ID)
            @kotlin.jvm.JvmField val VAI = block("VAI", VAI_ID)
            @kotlin.jvm.JvmField val CYRILLIC_EXTENDED_B = block("CYRILLIC_EXTENDED_B", CYRILLIC_EXTENDED_B_ID)
            @kotlin.jvm.JvmField val SAURASHTRA = block("SAURASHTRA", SAURASHTRA_ID)
            @kotlin.jvm.JvmField val KAYAH_LI = block("KAYAH_LI", KAYAH_LI_ID)
            @kotlin.jvm.JvmField val REJANG = block("REJANG", REJANG_ID)
            @kotlin.jvm.JvmField val CHAM = block("CHAM", CHAM_ID)
            @kotlin.jvm.JvmField val ANCIENT_SYMBOLS = block("ANCIENT_SYMBOLS", ANCIENT_SYMBOLS_ID)
            @kotlin.jvm.JvmField val PHAISTOS_DISC = block("PHAISTOS_DISC", PHAISTOS_DISC_ID)
            @kotlin.jvm.JvmField val LYCIAN = block("LYCIAN", LYCIAN_ID)
            @kotlin.jvm.JvmField val CARIAN = block("CARIAN", CARIAN_ID)
            @kotlin.jvm.JvmField val LYDIAN = block("LYDIAN", LYDIAN_ID)
            @kotlin.jvm.JvmField val MAHJONG_TILES = block("MAHJONG_TILES", MAHJONG_TILES_ID)
            @kotlin.jvm.JvmField val DOMINO_TILES = block("DOMINO_TILES", DOMINO_TILES_ID)
            @kotlin.jvm.JvmField val SAMARITAN = block("SAMARITAN", SAMARITAN_ID)
            @kotlin.jvm.JvmField val UNIFIED_CANADIAN_ABORIGINAL_SYLLABICS_EXTENDED = block("UNIFIED_CANADIAN_ABORIGINAL_SYLLABICS_EXTENDED", UNIFIED_CANADIAN_ABORIGINAL_SYLLABICS_EXTENDED_ID)
            @kotlin.jvm.JvmField val TAI_THAM = block("TAI_THAM", TAI_THAM_ID)
            @kotlin.jvm.JvmField val VEDIC_EXTENSIONS = block("VEDIC_EXTENSIONS", VEDIC_EXTENSIONS_ID)
            @kotlin.jvm.JvmField val LISU = block("LISU", LISU_ID)
            @kotlin.jvm.JvmField val BAMUM = block("BAMUM", BAMUM_ID)
            @kotlin.jvm.JvmField val COMMON_INDIC_NUMBER_FORMS = block("COMMON_INDIC_NUMBER_FORMS", COMMON_INDIC_NUMBER_FORMS_ID)
            @kotlin.jvm.JvmField val DEVANAGARI_EXTENDED = block("DEVANAGARI_EXTENDED", DEVANAGARI_EXTENDED_ID)
            @kotlin.jvm.JvmField val HANGUL_JAMO_EXTENDED_A = block("HANGUL_JAMO_EXTENDED_A", HANGUL_JAMO_EXTENDED_A_ID)
            @kotlin.jvm.JvmField val JAVANESE = block("JAVANESE", JAVANESE_ID)
            @kotlin.jvm.JvmField val MYANMAR_EXTENDED_A = block("MYANMAR_EXTENDED_A", MYANMAR_EXTENDED_A_ID)
            @kotlin.jvm.JvmField val TAI_VIET = block("TAI_VIET", TAI_VIET_ID)
            @kotlin.jvm.JvmField val MEETEI_MAYEK = block("MEETEI_MAYEK", MEETEI_MAYEK_ID)
            @kotlin.jvm.JvmField val HANGUL_JAMO_EXTENDED_B = block("HANGUL_JAMO_EXTENDED_B", HANGUL_JAMO_EXTENDED_B_ID)
            @kotlin.jvm.JvmField val IMPERIAL_ARAMAIC = block("IMPERIAL_ARAMAIC", IMPERIAL_ARAMAIC_ID)
            @kotlin.jvm.JvmField val OLD_SOUTH_ARABIAN = block("OLD_SOUTH_ARABIAN", OLD_SOUTH_ARABIAN_ID)
            @kotlin.jvm.JvmField val AVESTAN = block("AVESTAN", AVESTAN_ID)
            @kotlin.jvm.JvmField val INSCRIPTIONAL_PARTHIAN = block("INSCRIPTIONAL_PARTHIAN", INSCRIPTIONAL_PARTHIAN_ID)
            @kotlin.jvm.JvmField val INSCRIPTIONAL_PAHLAVI = block("INSCRIPTIONAL_PAHLAVI", INSCRIPTIONAL_PAHLAVI_ID)
            @kotlin.jvm.JvmField val OLD_TURKIC = block("OLD_TURKIC", OLD_TURKIC_ID)
            @kotlin.jvm.JvmField val RUMI_NUMERAL_SYMBOLS = block("RUMI_NUMERAL_SYMBOLS", RUMI_NUMERAL_SYMBOLS_ID)
            @kotlin.jvm.JvmField val KAITHI = block("KAITHI", KAITHI_ID)
            @kotlin.jvm.JvmField val EGYPTIAN_HIEROGLYPHS = block("EGYPTIAN_HIEROGLYPHS", EGYPTIAN_HIEROGLYPHS_ID)
            @kotlin.jvm.JvmField val ENCLOSED_ALPHANUMERIC_SUPPLEMENT = block("ENCLOSED_ALPHANUMERIC_SUPPLEMENT", ENCLOSED_ALPHANUMERIC_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val ENCLOSED_IDEOGRAPHIC_SUPPLEMENT = block("ENCLOSED_IDEOGRAPHIC_SUPPLEMENT", ENCLOSED_IDEOGRAPHIC_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_C = block("CJK_UNIFIED_IDEOGRAPHS_EXTENSION_C", CJK_UNIFIED_IDEOGRAPHS_EXTENSION_C_ID)
            @kotlin.jvm.JvmField val MANDAIC = block("MANDAIC", MANDAIC_ID)
            @kotlin.jvm.JvmField val BATAK = block("BATAK", BATAK_ID)
            @kotlin.jvm.JvmField val ETHIOPIC_EXTENDED_A = block("ETHIOPIC_EXTENDED_A", ETHIOPIC_EXTENDED_A_ID)
            @kotlin.jvm.JvmField val BRAHMI = block("BRAHMI", BRAHMI_ID)
            @kotlin.jvm.JvmField val BAMUM_SUPPLEMENT = block("BAMUM_SUPPLEMENT", BAMUM_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val KANA_SUPPLEMENT = block("KANA_SUPPLEMENT", KANA_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val PLAYING_CARDS = block("PLAYING_CARDS", PLAYING_CARDS_ID)
            @kotlin.jvm.JvmField val MISCELLANEOUS_SYMBOLS_AND_PICTOGRAPHS = block("MISCELLANEOUS_SYMBOLS_AND_PICTOGRAPHS", MISCELLANEOUS_SYMBOLS_AND_PICTOGRAPHS_ID)
            @kotlin.jvm.JvmField val EMOTICONS = block("EMOTICONS", EMOTICONS_ID)
            @kotlin.jvm.JvmField val TRANSPORT_AND_MAP_SYMBOLS = block("TRANSPORT_AND_MAP_SYMBOLS", TRANSPORT_AND_MAP_SYMBOLS_ID)
            @kotlin.jvm.JvmField val ALCHEMICAL_SYMBOLS = block("ALCHEMICAL_SYMBOLS", ALCHEMICAL_SYMBOLS_ID)
            @kotlin.jvm.JvmField val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_D = block("CJK_UNIFIED_IDEOGRAPHS_EXTENSION_D", CJK_UNIFIED_IDEOGRAPHS_EXTENSION_D_ID)
            @kotlin.jvm.JvmField val ARABIC_EXTENDED_A = block("ARABIC_EXTENDED_A", ARABIC_EXTENDED_A_ID)
            @kotlin.jvm.JvmField val ARABIC_MATHEMATICAL_ALPHABETIC_SYMBOLS = block("ARABIC_MATHEMATICAL_ALPHABETIC_SYMBOLS", ARABIC_MATHEMATICAL_ALPHABETIC_SYMBOLS_ID)
            @kotlin.jvm.JvmField val CHAKMA = block("CHAKMA", CHAKMA_ID)
            @kotlin.jvm.JvmField val MEETEI_MAYEK_EXTENSIONS = block("MEETEI_MAYEK_EXTENSIONS", MEETEI_MAYEK_EXTENSIONS_ID)
            @kotlin.jvm.JvmField val MEROITIC_CURSIVE = block("MEROITIC_CURSIVE", MEROITIC_CURSIVE_ID)
            @kotlin.jvm.JvmField val MEROITIC_HIEROGLYPHS = block("MEROITIC_HIEROGLYPHS", MEROITIC_HIEROGLYPHS_ID)
            @kotlin.jvm.JvmField val MIAO = block("MIAO", MIAO_ID)
            @kotlin.jvm.JvmField val SHARADA = block("SHARADA", SHARADA_ID)
            @kotlin.jvm.JvmField val SORA_SOMPENG = block("SORA_SOMPENG", SORA_SOMPENG_ID)
            @kotlin.jvm.JvmField val SUNDANESE_SUPPLEMENT = block("SUNDANESE_SUPPLEMENT", SUNDANESE_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val TAKRI = block("TAKRI", TAKRI_ID)
            @kotlin.jvm.JvmField val BASSA_VAH = block("BASSA_VAH", BASSA_VAH_ID)
            @kotlin.jvm.JvmField val CAUCASIAN_ALBANIAN = block("CAUCASIAN_ALBANIAN", CAUCASIAN_ALBANIAN_ID)
            @kotlin.jvm.JvmField val COPTIC_EPACT_NUMBERS = block("COPTIC_EPACT_NUMBERS", COPTIC_EPACT_NUMBERS_ID)
            @kotlin.jvm.JvmField val COMBINING_DIACRITICAL_MARKS_EXTENDED = block("COMBINING_DIACRITICAL_MARKS_EXTENDED", COMBINING_DIACRITICAL_MARKS_EXTENDED_ID)
            @kotlin.jvm.JvmField val DUPLOYAN = block("DUPLOYAN", DUPLOYAN_ID)
            @kotlin.jvm.JvmField val ELBASAN = block("ELBASAN", ELBASAN_ID)
            @kotlin.jvm.JvmField val GEOMETRIC_SHAPES_EXTENDED = block("GEOMETRIC_SHAPES_EXTENDED", GEOMETRIC_SHAPES_EXTENDED_ID)
            @kotlin.jvm.JvmField val GRANTHA = block("GRANTHA", GRANTHA_ID)
            @kotlin.jvm.JvmField val KHOJKI = block("KHOJKI", KHOJKI_ID)
            @kotlin.jvm.JvmField val KHUDAWADI = block("KHUDAWADI", KHUDAWADI_ID)
            @kotlin.jvm.JvmField val LATIN_EXTENDED_E = block("LATIN_EXTENDED_E", LATIN_EXTENDED_E_ID)
            @kotlin.jvm.JvmField val LINEAR_A = block("LINEAR_A", LINEAR_A_ID)
            @kotlin.jvm.JvmField val MAHAJANI = block("MAHAJANI", MAHAJANI_ID)
            @kotlin.jvm.JvmField val MANICHAEAN = block("MANICHAEAN", MANICHAEAN_ID)
            @kotlin.jvm.JvmField val MENDE_KIKAKUI = block("MENDE_KIKAKUI", MENDE_KIKAKUI_ID)
            @kotlin.jvm.JvmField val MODI = block("MODI", MODI_ID)
            @kotlin.jvm.JvmField val MRO = block("MRO", MRO_ID)
            @kotlin.jvm.JvmField val MYANMAR_EXTENDED_B = block("MYANMAR_EXTENDED_B", MYANMAR_EXTENDED_B_ID)
            @kotlin.jvm.JvmField val NABATAEAN = block("NABATAEAN", NABATAEAN_ID)
            @kotlin.jvm.JvmField val OLD_NORTH_ARABIAN = block("OLD_NORTH_ARABIAN", OLD_NORTH_ARABIAN_ID)
            @kotlin.jvm.JvmField val OLD_PERMIC = block("OLD_PERMIC", OLD_PERMIC_ID)
            @kotlin.jvm.JvmField val ORNAMENTAL_DINGBATS = block("ORNAMENTAL_DINGBATS", ORNAMENTAL_DINGBATS_ID)
            @kotlin.jvm.JvmField val PAHAWH_HMONG = block("PAHAWH_HMONG", PAHAWH_HMONG_ID)
            @kotlin.jvm.JvmField val PALMYRENE = block("PALMYRENE", PALMYRENE_ID)
            @kotlin.jvm.JvmField val PAU_CIN_HAU = block("PAU_CIN_HAU", PAU_CIN_HAU_ID)
            @kotlin.jvm.JvmField val PSALTER_PAHLAVI = block("PSALTER_PAHLAVI", PSALTER_PAHLAVI_ID)
            @kotlin.jvm.JvmField val SHORTHAND_FORMAT_CONTROLS = block("SHORTHAND_FORMAT_CONTROLS", SHORTHAND_FORMAT_CONTROLS_ID)
            @kotlin.jvm.JvmField val SIDDHAM = block("SIDDHAM", SIDDHAM_ID)
            @kotlin.jvm.JvmField val SINHALA_ARCHAIC_NUMBERS = block("SINHALA_ARCHAIC_NUMBERS", SINHALA_ARCHAIC_NUMBERS_ID)
            @kotlin.jvm.JvmField val SUPPLEMENTAL_ARROWS_C = block("SUPPLEMENTAL_ARROWS_C", SUPPLEMENTAL_ARROWS_C_ID)
            @kotlin.jvm.JvmField val TIRHUTA = block("TIRHUTA", TIRHUTA_ID)
            @kotlin.jvm.JvmField val WARANG_CITI = block("WARANG_CITI", WARANG_CITI_ID)
            @kotlin.jvm.JvmField val AHOM = block("AHOM", AHOM_ID)
            @kotlin.jvm.JvmField val ANATOLIAN_HIEROGLYPHS = block("ANATOLIAN_HIEROGLYPHS", ANATOLIAN_HIEROGLYPHS_ID)
            @kotlin.jvm.JvmField val CHEROKEE_SUPPLEMENT = block("CHEROKEE_SUPPLEMENT", CHEROKEE_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_E = block("CJK_UNIFIED_IDEOGRAPHS_EXTENSION_E", CJK_UNIFIED_IDEOGRAPHS_EXTENSION_E_ID)
            @kotlin.jvm.JvmField val EARLY_DYNASTIC_CUNEIFORM = block("EARLY_DYNASTIC_CUNEIFORM", EARLY_DYNASTIC_CUNEIFORM_ID)
            @kotlin.jvm.JvmField val HATRAN = block("HATRAN", HATRAN_ID)
            @kotlin.jvm.JvmField val MULTANI = block("MULTANI", MULTANI_ID)
            @kotlin.jvm.JvmField val OLD_HUNGARIAN = block("OLD_HUNGARIAN", OLD_HUNGARIAN_ID)
            @kotlin.jvm.JvmField val SUPPLEMENTAL_SYMBOLS_AND_PICTOGRAPHS = block("SUPPLEMENTAL_SYMBOLS_AND_PICTOGRAPHS", SUPPLEMENTAL_SYMBOLS_AND_PICTOGRAPHS_ID)
            @kotlin.jvm.JvmField val SUTTON_SIGNWRITING = block("SUTTON_SIGNWRITING", SUTTON_SIGNWRITING_ID)
            @kotlin.jvm.JvmField val ADLAM = block("ADLAM", ADLAM_ID)
            @kotlin.jvm.JvmField val BHAIKSUKI = block("BHAIKSUKI", BHAIKSUKI_ID)
            @kotlin.jvm.JvmField val CYRILLIC_EXTENDED_C = block("CYRILLIC_EXTENDED_C", CYRILLIC_EXTENDED_C_ID)
            @kotlin.jvm.JvmField val GLAGOLITIC_SUPPLEMENT = block("GLAGOLITIC_SUPPLEMENT", GLAGOLITIC_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val IDEOGRAPHIC_SYMBOLS_AND_PUNCTUATION = block("IDEOGRAPHIC_SYMBOLS_AND_PUNCTUATION", IDEOGRAPHIC_SYMBOLS_AND_PUNCTUATION_ID)
            @kotlin.jvm.JvmField val MARCHEN = block("MARCHEN", MARCHEN_ID)
            @kotlin.jvm.JvmField val MONGOLIAN_SUPPLEMENT = block("MONGOLIAN_SUPPLEMENT", MONGOLIAN_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val NEWA = block("NEWA", NEWA_ID)
            @kotlin.jvm.JvmField val OSAGE = block("OSAGE", OSAGE_ID)
            @kotlin.jvm.JvmField val TANGUT = block("TANGUT", TANGUT_ID)
            @kotlin.jvm.JvmField val TANGUT_COMPONENTS = block("TANGUT_COMPONENTS", TANGUT_COMPONENTS_ID)
            @kotlin.jvm.JvmField val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_F = block("CJK_UNIFIED_IDEOGRAPHS_EXTENSION_F", CJK_UNIFIED_IDEOGRAPHS_EXTENSION_F_ID)
            @kotlin.jvm.JvmField val KANA_EXTENDED_A = block("KANA_EXTENDED_A", KANA_EXTENDED_A_ID)
            @kotlin.jvm.JvmField val MASARAM_GONDI = block("MASARAM_GONDI", MASARAM_GONDI_ID)
            @kotlin.jvm.JvmField val NUSHU = block("NUSHU", NUSHU_ID)
            @kotlin.jvm.JvmField val SOYOMBO = block("SOYOMBO", SOYOMBO_ID)
            @kotlin.jvm.JvmField val SYRIAC_SUPPLEMENT = block("SYRIAC_SUPPLEMENT", SYRIAC_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val ZANABAZAR_SQUARE = block("ZANABAZAR_SQUARE", ZANABAZAR_SQUARE_ID)
            @kotlin.jvm.JvmField val CHESS_SYMBOLS = block("CHESS_SYMBOLS", CHESS_SYMBOLS_ID)
            @kotlin.jvm.JvmField val DOGRA = block("DOGRA", DOGRA_ID)
            @kotlin.jvm.JvmField val GEORGIAN_EXTENDED = block("GEORGIAN_EXTENDED", GEORGIAN_EXTENDED_ID)
            @kotlin.jvm.JvmField val GUNJALA_GONDI = block("GUNJALA_GONDI", GUNJALA_GONDI_ID)
            @kotlin.jvm.JvmField val HANIFI_ROHINGYA = block("HANIFI_ROHINGYA", HANIFI_ROHINGYA_ID)
            @kotlin.jvm.JvmField val INDIC_SIYAQ_NUMBERS = block("INDIC_SIYAQ_NUMBERS", INDIC_SIYAQ_NUMBERS_ID)
            @kotlin.jvm.JvmField val MAKASAR = block("MAKASAR", MAKASAR_ID)
            @kotlin.jvm.JvmField val MAYAN_NUMERALS = block("MAYAN_NUMERALS", MAYAN_NUMERALS_ID)
            @kotlin.jvm.JvmField val MEDEFAIDRIN = block("MEDEFAIDRIN", MEDEFAIDRIN_ID)
            @kotlin.jvm.JvmField val OLD_SOGDIAN = block("OLD_SOGDIAN", OLD_SOGDIAN_ID)
            @kotlin.jvm.JvmField val SOGDIAN = block("SOGDIAN", SOGDIAN_ID)
            @kotlin.jvm.JvmField val EGYPTIAN_HIEROGLYPH_FORMAT_CONTROLS = block("EGYPTIAN_HIEROGLYPH_FORMAT_CONTROLS", EGYPTIAN_HIEROGLYPH_FORMAT_CONTROLS_ID)
            @kotlin.jvm.JvmField val ELYMAIC = block("ELYMAIC", ELYMAIC_ID)
            @kotlin.jvm.JvmField val NANDINAGARI = block("NANDINAGARI", NANDINAGARI_ID)
            @kotlin.jvm.JvmField val NYIAKENG_PUACHUE_HMONG = block("NYIAKENG_PUACHUE_HMONG", NYIAKENG_PUACHUE_HMONG_ID)
            @kotlin.jvm.JvmField val OTTOMAN_SIYAQ_NUMBERS = block("OTTOMAN_SIYAQ_NUMBERS", OTTOMAN_SIYAQ_NUMBERS_ID)
            @kotlin.jvm.JvmField val SMALL_KANA_EXTENSION = block("SMALL_KANA_EXTENSION", SMALL_KANA_EXTENSION_ID)
            @kotlin.jvm.JvmField val SYMBOLS_AND_PICTOGRAPHS_EXTENDED_A = block("SYMBOLS_AND_PICTOGRAPHS_EXTENDED_A", SYMBOLS_AND_PICTOGRAPHS_EXTENDED_A_ID)
            @kotlin.jvm.JvmField val TAMIL_SUPPLEMENT = block("TAMIL_SUPPLEMENT", TAMIL_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val WANCHO = block("WANCHO", WANCHO_ID)
            @kotlin.jvm.JvmField val CHORASMIAN = block("CHORASMIAN", CHORASMIAN_ID)
            @kotlin.jvm.JvmField val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_G = block("CJK_UNIFIED_IDEOGRAPHS_EXTENSION_G", CJK_UNIFIED_IDEOGRAPHS_EXTENSION_G_ID)
            @kotlin.jvm.JvmField val DIVES_AKURU = block("DIVES_AKURU", DIVES_AKURU_ID)
            @kotlin.jvm.JvmField val KHITAN_SMALL_SCRIPT = block("KHITAN_SMALL_SCRIPT", KHITAN_SMALL_SCRIPT_ID)
            @kotlin.jvm.JvmField val LISU_SUPPLEMENT = block("LISU_SUPPLEMENT", LISU_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val SYMBOLS_FOR_LEGACY_COMPUTING = block("SYMBOLS_FOR_LEGACY_COMPUTING", SYMBOLS_FOR_LEGACY_COMPUTING_ID)
            @kotlin.jvm.JvmField val TANGUT_SUPPLEMENT = block("TANGUT_SUPPLEMENT", TANGUT_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val YEZIDI = block("YEZIDI", YEZIDI_ID)
            @kotlin.jvm.JvmField val ARABIC_EXTENDED_B = block("ARABIC_EXTENDED_B", ARABIC_EXTENDED_B_ID)
            @kotlin.jvm.JvmField val CYPRO_MINOAN = block("CYPRO_MINOAN", CYPRO_MINOAN_ID)
            @kotlin.jvm.JvmField val ETHIOPIC_EXTENDED_B = block("ETHIOPIC_EXTENDED_B", ETHIOPIC_EXTENDED_B_ID)
            @kotlin.jvm.JvmField val KANA_EXTENDED_B = block("KANA_EXTENDED_B", KANA_EXTENDED_B_ID)
            @kotlin.jvm.JvmField val LATIN_EXTENDED_F = block("LATIN_EXTENDED_F", LATIN_EXTENDED_F_ID)
            @kotlin.jvm.JvmField val LATIN_EXTENDED_G = block("LATIN_EXTENDED_G", LATIN_EXTENDED_G_ID)
            @kotlin.jvm.JvmField val OLD_UYGHUR = block("OLD_UYGHUR", OLD_UYGHUR_ID)
            @kotlin.jvm.JvmField val TANGSA = block("TANGSA", TANGSA_ID)
            @kotlin.jvm.JvmField val TOTO = block("TOTO", TOTO_ID)
            @kotlin.jvm.JvmField val UNIFIED_CANADIAN_ABORIGINAL_SYLLABICS_EXTENDED_A = block("UNIFIED_CANADIAN_ABORIGINAL_SYLLABICS_EXTENDED_A", UNIFIED_CANADIAN_ABORIGINAL_SYLLABICS_EXTENDED_A_ID)
            @kotlin.jvm.JvmField val VITHKUQI = block("VITHKUQI", VITHKUQI_ID)
            @kotlin.jvm.JvmField val ZNAMENNY_MUSICAL_NOTATION = block("ZNAMENNY_MUSICAL_NOTATION", ZNAMENNY_MUSICAL_NOTATION_ID)
            @kotlin.jvm.JvmField val ARABIC_EXTENDED_C = block("ARABIC_EXTENDED_C", ARABIC_EXTENDED_C_ID)
            @kotlin.jvm.JvmField val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_H = block("CJK_UNIFIED_IDEOGRAPHS_EXTENSION_H", CJK_UNIFIED_IDEOGRAPHS_EXTENSION_H_ID)
            @kotlin.jvm.JvmField val CYRILLIC_EXTENDED_D = block("CYRILLIC_EXTENDED_D", CYRILLIC_EXTENDED_D_ID)
            @kotlin.jvm.JvmField val DEVANAGARI_EXTENDED_A = block("DEVANAGARI_EXTENDED_A", DEVANAGARI_EXTENDED_A_ID)
            @kotlin.jvm.JvmField val KAKTOVIK_NUMERALS = block("KAKTOVIK_NUMERALS", KAKTOVIK_NUMERALS_ID)
            @kotlin.jvm.JvmField val KAWI = block("KAWI", KAWI_ID)
            @kotlin.jvm.JvmField val NAG_MUNDARI = block("NAG_MUNDARI", NAG_MUNDARI_ID)
            @kotlin.jvm.JvmField val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_I = block("CJK_UNIFIED_IDEOGRAPHS_EXTENSION_I", CJK_UNIFIED_IDEOGRAPHS_EXTENSION_I_ID)
            @kotlin.jvm.JvmField val EGYPTIAN_HIEROGLYPHS_EXTENDED_A = block("EGYPTIAN_HIEROGLYPHS_EXTENDED_A", EGYPTIAN_HIEROGLYPHS_EXTENDED_A_ID)
            @kotlin.jvm.JvmField val GARAY = block("GARAY", GARAY_ID)
            @kotlin.jvm.JvmField val GURUNG_KHEMA = block("GURUNG_KHEMA", GURUNG_KHEMA_ID)
            @kotlin.jvm.JvmField val KIRAT_RAI = block("KIRAT_RAI", KIRAT_RAI_ID)
            @kotlin.jvm.JvmField val MYANMAR_EXTENDED_C = block("MYANMAR_EXTENDED_C", MYANMAR_EXTENDED_C_ID)
            @kotlin.jvm.JvmField val OL_ONAL = block("OL_ONAL", OL_ONAL_ID)
            @kotlin.jvm.JvmField val SUNUWAR = block("SUNUWAR", SUNUWAR_ID)
            @kotlin.jvm.JvmField val SYMBOLS_FOR_LEGACY_COMPUTING_SUPPLEMENT = block("SYMBOLS_FOR_LEGACY_COMPUTING_SUPPLEMENT", SYMBOLS_FOR_LEGACY_COMPUTING_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val TODHRI = block("TODHRI", TODHRI_ID)
            @kotlin.jvm.JvmField val TULU_TIGALARI = block("TULU_TIGALARI", TULU_TIGALARI_ID)
            @kotlin.jvm.JvmField val BERIA_ERFE = block("BERIA_ERFE", BERIA_ERFE_ID)
            @kotlin.jvm.JvmField val CJK_UNIFIED_IDEOGRAPHS_EXTENSION_J = block("CJK_UNIFIED_IDEOGRAPHS_EXTENSION_J", CJK_UNIFIED_IDEOGRAPHS_EXTENSION_J_ID)
            @kotlin.jvm.JvmField val MISCELLANEOUS_SYMBOLS_SUPPLEMENT = block("MISCELLANEOUS_SYMBOLS_SUPPLEMENT", MISCELLANEOUS_SYMBOLS_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val SHARADA_SUPPLEMENT = block("SHARADA_SUPPLEMENT", SHARADA_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val SIDETIC = block("SIDETIC", SIDETIC_ID)
            @kotlin.jvm.JvmField val TAI_YO = block("TAI_YO", TAI_YO_ID)
            @kotlin.jvm.JvmField val TANGUT_COMPONENTS_SUPPLEMENT = block("TANGUT_COMPONENTS_SUPPLEMENT", TANGUT_COMPONENTS_SUPPLEMENT_ID)
            @kotlin.jvm.JvmField val TOLONG_SIKI = block("TOLONG_SIKI", TOLONG_SIKI_ID)
            @kotlin.jvm.JvmField val INVALID_CODE = block("INVALID_CODE", INVALID_CODE_ID)

            private val names by lazy {
                buildMap {
                    for (candidate in blocks) {
                        val item = checkNotNull(candidate)
                        val name = getPropertyValueName(UProperty.BLOCK, item.id, UProperty.NameChoice.LONG)
                        put(normalize(checkNotNull(name)), item)
                    }
                }
            }

            private fun normalize(name: String): String =
                name.uppercase().filterNot { it == ' ' || it == '_' || it == '-' }

            fun getInstance(id: Int): UnicodeBlock = blocks.getOrNull(id) ?: INVALID_CODE
            fun of(ch: Int): UnicodeBlock = if (ch > MAX_VALUE) INVALID_CODE else
                getInstance(getIntPropertyValue(ch, UProperty.BLOCK))
            fun forName(blockName: String): UnicodeBlock = names[normalize(blockName)] ?: throw IllegalArgumentException()
        }
    }

    interface EastAsianWidth {
        companion object {
            const val NEUTRAL = 0
            const val AMBIGUOUS = 1
            const val HALFWIDTH = 2
            const val FULLWIDTH = 3
            const val NARROW = 4
            const val WIDE = 5
            @Deprecated("Use getIntPropertyMaxValue or the canonical property name") const val COUNT = 6
        }
    }

    interface DecompositionType {
        companion object {
            const val NONE = 0
            const val CANONICAL = 1
            const val COMPAT = 2
            const val CIRCLE = 3
            const val FINAL = 4
            const val FONT = 5
            const val FRACTION = 6
            const val INITIAL = 7
            const val ISOLATED = 8
            const val MEDIAL = 9
            const val NARROW = 10
            const val NOBREAK = 11
            const val SMALL = 12
            const val SQUARE = 13
            const val SUB = 14
            const val SUPER = 15
            const val VERTICAL = 16
            const val WIDE = 17
            @Deprecated("Use getIntPropertyMaxValue or the canonical property name") const val COUNT = 18
        }
    }

    interface JoiningGroup {
        companion object {
            const val NO_JOINING_GROUP = 0
            const val AIN = 1
            const val ALAPH = 2
            const val ALEF = 3
            const val BEH = 4
            const val BETH = 5
            const val DAL = 6
            const val DALATH_RISH = 7
            const val E = 8
            const val FEH = 9
            const val FINAL_SEMKATH = 10
            const val GAF = 11
            const val GAMAL = 12
            const val HAH = 13
            const val TEH_MARBUTA_GOAL = 14
            const val HAMZA_ON_HEH_GOAL = TEH_MARBUTA_GOAL
            const val HE = 15
            const val HEH = 16
            const val HEH_GOAL = 17
            const val HETH = 18
            const val KAF = 19
            const val KAPH = 20
            const val KNOTTED_HEH = 21
            const val LAM = 22
            const val LAMADH = 23
            const val MEEM = 24
            const val MIM = 25
            const val NOON = 26
            const val NUN = 27
            const val PE = 28
            const val QAF = 29
            const val QAPH = 30
            const val REH = 31
            const val REVERSED_PE = 32
            const val SAD = 33
            const val SADHE = 34
            const val SEEN = 35
            const val SEMKATH = 36
            const val SHIN = 37
            const val SWASH_KAF = 38
            const val SYRIAC_WAW = 39
            const val TAH = 40
            const val TAW = 41
            const val TEH_MARBUTA = 42
            const val TETH = 43
            const val WAW = 44
            const val YEH = 45
            const val YEH_BARREE = 46
            const val YEH_WITH_TAIL = 47
            const val YUDH = 48
            const val YUDH_HE = 49
            const val ZAIN = 50
            const val FE = 51
            const val KHAPH = 52
            const val ZHAIN = 53
            const val BURUSHASKI_YEH_BARREE = 54
            const val FARSI_YEH = 55
            const val NYA = 56
            const val ROHINGYA_YEH = 57
            const val MANICHAEAN_ALEPH = 58
            const val MANICHAEAN_AYIN = 59
            const val MANICHAEAN_BETH = 60
            const val MANICHAEAN_DALETH = 61
            const val MANICHAEAN_DHAMEDH = 62
            const val MANICHAEAN_FIVE = 63
            const val MANICHAEAN_GIMEL = 64
            const val MANICHAEAN_HETH = 65
            const val MANICHAEAN_HUNDRED = 66
            const val MANICHAEAN_KAPH = 67
            const val MANICHAEAN_LAMEDH = 68
            const val MANICHAEAN_MEM = 69
            const val MANICHAEAN_NUN = 70
            const val MANICHAEAN_ONE = 71
            const val MANICHAEAN_PE = 72
            const val MANICHAEAN_QOPH = 73
            const val MANICHAEAN_RESH = 74
            const val MANICHAEAN_SADHE = 75
            const val MANICHAEAN_SAMEKH = 76
            const val MANICHAEAN_TAW = 77
            const val MANICHAEAN_TEN = 78
            const val MANICHAEAN_TETH = 79
            const val MANICHAEAN_THAMEDH = 80
            const val MANICHAEAN_TWENTY = 81
            const val MANICHAEAN_WAW = 82
            const val MANICHAEAN_YODH = 83
            const val MANICHAEAN_ZAYIN = 84
            const val STRAIGHT_WAW = 85
            const val AFRICAN_FEH = 86
            const val AFRICAN_NOON = 87
            const val AFRICAN_QAF = 88
            const val MALAYALAM_BHA = 89
            const val MALAYALAM_JA = 90
            const val MALAYALAM_LLA = 91
            const val MALAYALAM_LLLA = 92
            const val MALAYALAM_NGA = 93
            const val MALAYALAM_NNA = 94
            const val MALAYALAM_NNNA = 95
            const val MALAYALAM_NYA = 96
            const val MALAYALAM_RA = 97
            const val MALAYALAM_SSA = 98
            const val MALAYALAM_TTA = 99
            const val HANIFI_ROHINGYA_KINNA_YA = 100
            const val HANIFI_ROHINGYA_PA = 101
            const val THIN_YEH = 102
            const val VERTICAL_TAIL = 103
            const val KASHMIRI_YEH = 104
            const val THIN_NOON = 105
            @Deprecated("Use getIntPropertyMaxValue or the canonical property name") const val COUNT = 106
        }
    }

    interface GraphemeClusterBreak {
        companion object {
            const val OTHER = 0
            const val CONTROL = 1
            const val CR = 2
            const val EXTEND = 3
            const val L = 4
            const val LF = 5
            const val LV = 6
            const val LVT = 7
            const val T = 8
            const val V = 9
            const val SPACING_MARK = 10
            const val PREPEND = 11
            const val REGIONAL_INDICATOR = 12
            const val E_BASE = 13
            const val E_BASE_GAZ = 14
            const val E_MODIFIER = 15
            const val GLUE_AFTER_ZWJ = 16
            const val ZWJ = 17
            @Deprecated("Use getIntPropertyMaxValue or the canonical property name") const val COUNT = 18
        }
    }

    interface WordBreak {
        companion object {
            const val OTHER = 0
            const val ALETTER = 1
            const val FORMAT = 2
            const val KATAKANA = 3
            const val MIDLETTER = 4
            const val MIDNUM = 5
            const val NUMERIC = 6
            const val EXTENDNUMLET = 7
            const val CR = 8
            const val EXTEND = 9
            const val LF = 10
            const val MIDNUMLET = 11
            const val NEWLINE = 12
            const val REGIONAL_INDICATOR = 13
            const val HEBREW_LETTER = 14
            const val SINGLE_QUOTE = 15
            const val DOUBLE_QUOTE = 16
            const val E_BASE = 17
            const val E_BASE_GAZ = 18
            const val E_MODIFIER = 19
            const val GLUE_AFTER_ZWJ = 20
            const val ZWJ = 21
            const val WSEGSPACE = 22
            @Deprecated("Use getIntPropertyMaxValue or the canonical property name") const val COUNT = 23
        }
    }

    interface SentenceBreak {
        companion object {
            const val OTHER = 0
            const val ATERM = 1
            const val CLOSE = 2
            const val FORMAT = 3
            const val LOWER = 4
            const val NUMERIC = 5
            const val OLETTER = 6
            const val SEP = 7
            const val SP = 8
            const val STERM = 9
            const val UPPER = 10
            const val CR = 11
            const val EXTEND = 12
            const val LF = 13
            const val SCONTINUE = 14
            @Deprecated("Use getIntPropertyMaxValue or the canonical property name") const val COUNT = 15
        }
    }

    interface LineBreak {
        companion object {
            const val UNKNOWN = 0
            const val AMBIGUOUS = 1
            const val ALPHABETIC = 2
            const val BREAK_BOTH = 3
            const val BREAK_AFTER = 4
            const val BREAK_BEFORE = 5
            const val MANDATORY_BREAK = 6
            const val CONTINGENT_BREAK = 7
            const val CLOSE_PUNCTUATION = 8
            const val COMBINING_MARK = 9
            const val CARRIAGE_RETURN = 10
            const val EXCLAMATION = 11
            const val GLUE = 12
            const val HYPHEN = 13
            const val IDEOGRAPHIC = 14
            const val INSEPERABLE = 15
            const val INSEPARABLE = 15
            const val INFIX_NUMERIC = 16
            const val LINE_FEED = 17
            const val NONSTARTER = 18
            const val NUMERIC = 19
            const val OPEN_PUNCTUATION = 20
            const val POSTFIX_NUMERIC = 21
            const val PREFIX_NUMERIC = 22
            const val QUOTATION = 23
            const val COMPLEX_CONTEXT = 24
            const val SURROGATE = 25
            const val SPACE = 26
            const val BREAK_SYMBOLS = 27
            const val ZWSPACE = 28
            const val NEXT_LINE = 29
            const val WORD_JOINER = 30
            const val H2 = 31
            const val H3 = 32
            const val JL = 33
            const val JT = 34
            const val JV = 35
            const val CLOSE_PARENTHESIS = 36
            const val CONDITIONAL_JAPANESE_STARTER = 37
            const val HEBREW_LETTER = 38
            const val REGIONAL_INDICATOR = 39
            const val E_BASE = 40
            const val E_MODIFIER = 41
            const val ZWJ = 42
            const val AKSARA = 43
            const val AKSARA_PREBASE = 44
            const val AKSARA_START = 45
            const val VIRAMA_FINAL = 46
            const val VIRAMA = 47
            const val UNAMBIGUOUS_HYPHEN = 48
            @Deprecated("Use getIntPropertyMaxValue or the canonical property name") const val COUNT = 49
        }
    }

    interface IndicPositionalCategory {
        companion object {
            const val NA = 0
            const val BOTTOM = 1
            const val BOTTOM_AND_LEFT = 2
            const val BOTTOM_AND_RIGHT = 3
            const val LEFT = 4
            const val LEFT_AND_RIGHT = 5
            const val OVERSTRUCK = 6
            const val RIGHT = 7
            const val TOP = 8
            const val TOP_AND_BOTTOM = 9
            const val TOP_AND_BOTTOM_AND_RIGHT = 10
            const val TOP_AND_LEFT = 11
            const val TOP_AND_LEFT_AND_RIGHT = 12
            const val TOP_AND_RIGHT = 13
            const val VISUAL_ORDER_LEFT = 14
            const val TOP_AND_BOTTOM_AND_LEFT = 15
        }
    }

    interface IndicSyllabicCategory {
        companion object {
            const val OTHER = 0
            const val AVAGRAHA = 1
            const val BINDU = 2
            const val BRAHMI_JOINING_NUMBER = 3
            const val CANTILLATION_MARK = 4
            const val CONSONANT = 5
            const val CONSONANT_DEAD = 6
            const val CONSONANT_FINAL = 7
            const val CONSONANT_HEAD_LETTER = 8
            const val CONSONANT_INITIAL_POSTFIXED = 9
            const val CONSONANT_KILLER = 10
            const val CONSONANT_MEDIAL = 11
            const val CONSONANT_PLACEHOLDER = 12
            const val CONSONANT_PRECEDING_REPHA = 13
            const val CONSONANT_PREFIXED = 14
            const val CONSONANT_SUBJOINED = 15
            const val CONSONANT_SUCCEEDING_REPHA = 16
            const val CONSONANT_WITH_STACKER = 17
            const val GEMINATION_MARK = 18
            const val INVISIBLE_STACKER = 19
            const val JOINER = 20
            const val MODIFYING_LETTER = 21
            const val NON_JOINER = 22
            const val NUKTA = 23
            const val NUMBER = 24
            const val NUMBER_JOINER = 25
            const val PURE_KILLER = 26
            const val REGISTER_SHIFTER = 27
            const val SYLLABLE_MODIFIER = 28
            const val TONE_LETTER = 29
            const val TONE_MARK = 30
            const val VIRAMA = 31
            const val VISARGA = 32
            const val VOWEL = 33
            const val VOWEL_DEPENDENT = 34
            const val VOWEL_INDEPENDENT = 35
            const val REORDERING_KILLER = 36
        }
    }

    interface VerticalOrientation {
        companion object {
            const val ROTATED = 0
            const val TRANSFORMED_ROTATED = 1
            const val TRANSFORMED_UPRIGHT = 2
            const val UPRIGHT = 3
        }
    }

    enum class IndicConjunctBreak { NONE, CONSONANT, EXTEND, LINKER }

    interface JoiningType {
        companion object {
            const val NON_JOINING = 0
            const val JOIN_CAUSING = 1
            const val DUAL_JOINING = 2
            const val LEFT_JOINING = 3
            const val RIGHT_JOINING = 4
            const val TRANSPARENT = 5
            @Deprecated("Use property maximum") const val COUNT = 6
        }
    }
    interface BidiPairedBracketType {
        companion object {
            const val NONE = 0
            const val OPEN = 1
            const val CLOSE = 2
            @Deprecated("Use property maximum") const val COUNT = 3
        }
    }
    interface NumericType {
        companion object {
            const val NONE = 0
            const val DECIMAL = 1
            const val DIGIT = 2
            const val NUMERIC = 3
            @Deprecated("Use property maximum") const val COUNT = 4
        }
    }
    interface HangulSyllableType {
        companion object {
            const val NOT_APPLICABLE = 0
            const val LEADING_JAMO = 1
            const val VOWEL_JAMO = 2
            const val TRAILING_JAMO = 3
            const val LV_SYLLABLE = 4
            const val LVT_SYLLABLE = 5
            @Deprecated("Use property maximum") const val COUNT = 6
        }
    }
    enum class IdentifierStatus { RESTRICTED, ALLOWED }
    enum class IdentifierType { NOT_CHARACTER, DEPRECATED, DEFAULT_IGNORABLE, NOT_NFKC, NOT_XID, EXCLUSION, OBSOLETE, TECHNICAL, UNCOMMON_USE, LIMITED_USE, INCLUSION, RECOMMENDED }
    private class UCharacterTypeIterator : RangeValueIterator {
        private var iterator=typeRanges()
        override fun next(element: RangeValueIterator.Element): Boolean {
            if(!iterator.hasNext())return false
            val range=iterator.next()
            if(range.leadSurrogate)return false
            element.start=range.startCodePoint;element.limit=range.endCodePoint+1;element.value=range.value
            return true
        }
        override fun reset() { iterator=typeRanges() }
        private fun typeRanges(): Iterator<Trie2.Range> = UCharacterProperty.INSTANCE.m_trie_.iterator(Trie2.ValueMapper {it and UCharacterProperty.TYPE_MASK})
    }
    companion object {
        fun getTypeIterator(): RangeValueIterator = UCharacterTypeIterator()
        fun hasIdentifierType(c: Int, type: IdentifierType): Boolean = UCharacterProperty.INSTANCE.hasIDType(c, type.ordinal)
        fun getIdentifierTypes(c: Int, types: MutableSet<IdentifierType>): Int = UCharacterProperty.INSTANCE.getIDTypes(c, types)

        fun getPropertyName(property: Int, nameChoice: Int): String? = UPropertyAliases.INSTANCE.getPropertyName(property, nameChoice)
        fun getPropertyEnum(propertyAlias: CharSequence): Int {
            val value = UPropertyAliases.INSTANCE.getPropertyEnum(propertyAlias)
            if (value == -1) throw IllegalIcuArgumentException("Invalid name: $propertyAlias")
            return value
        }
        fun getPropertyValueName(property: Int, value: Int, nameChoice: Int): String? {
            // Combining classes are unsigned bytes, including values with no UCD alias.
            if ((property == UProperty.CANONICAL_COMBINING_CLASS || property == UProperty.LEAD_CANONICAL_COMBINING_CLASS || property == UProperty.TRAIL_CANONICAL_COMBINING_CLASS)
                && value in 0..255 && nameChoice >= 0 && nameChoice < UProperty.NameChoice.COUNT) {
                try { return UPropertyAliases.INSTANCE.getPropertyValueName(property, value, nameChoice) }
                catch (_: IllegalArgumentException) { return null }
            }
            return UPropertyAliases.INSTANCE.getPropertyValueName(property, value, nameChoice)
        }
        fun getPropertyValueEnum(property: Int, valueAlias: CharSequence): Int {
            val value = UPropertyAliases.INSTANCE.getPropertyValueEnum(property, valueAlias)
            if (value == -1) throw IllegalIcuArgumentException("Invalid name: $valueAlias")
            return value
        }
        fun getPropertyValueEnumNoThrow(property: Int, valueAlias: CharSequence): Int = UPropertyAliases.INSTANCE.getPropertyValueEnumNoThrow(property, valueAlias)

        const val UNASSIGNED: Byte = UCharacterEnums.ECharacterCategory.UNASSIGNED
        const val GENERAL_OTHER_TYPES: Byte = UCharacterEnums.ECharacterCategory.GENERAL_OTHER_TYPES
        const val UPPERCASE_LETTER: Byte = UCharacterEnums.ECharacterCategory.UPPERCASE_LETTER
        const val LOWERCASE_LETTER: Byte = UCharacterEnums.ECharacterCategory.LOWERCASE_LETTER
        const val TITLECASE_LETTER: Byte = UCharacterEnums.ECharacterCategory.TITLECASE_LETTER
        const val MODIFIER_LETTER: Byte = UCharacterEnums.ECharacterCategory.MODIFIER_LETTER
        const val OTHER_LETTER: Byte = UCharacterEnums.ECharacterCategory.OTHER_LETTER
        const val NON_SPACING_MARK: Byte = UCharacterEnums.ECharacterCategory.NON_SPACING_MARK
        const val ENCLOSING_MARK: Byte = UCharacterEnums.ECharacterCategory.ENCLOSING_MARK
        const val COMBINING_SPACING_MARK: Byte = UCharacterEnums.ECharacterCategory.COMBINING_SPACING_MARK
        const val DECIMAL_DIGIT_NUMBER: Byte = UCharacterEnums.ECharacterCategory.DECIMAL_DIGIT_NUMBER
        const val LETTER_NUMBER: Byte = UCharacterEnums.ECharacterCategory.LETTER_NUMBER
        const val OTHER_NUMBER: Byte = UCharacterEnums.ECharacterCategory.OTHER_NUMBER
        const val SPACE_SEPARATOR: Byte = UCharacterEnums.ECharacterCategory.SPACE_SEPARATOR
        const val LINE_SEPARATOR: Byte = UCharacterEnums.ECharacterCategory.LINE_SEPARATOR
        const val PARAGRAPH_SEPARATOR: Byte = UCharacterEnums.ECharacterCategory.PARAGRAPH_SEPARATOR
        const val CONTROL: Byte = UCharacterEnums.ECharacterCategory.CONTROL
        const val FORMAT: Byte = UCharacterEnums.ECharacterCategory.FORMAT
        const val PRIVATE_USE: Byte = UCharacterEnums.ECharacterCategory.PRIVATE_USE
        const val SURROGATE: Byte = UCharacterEnums.ECharacterCategory.SURROGATE
        const val DASH_PUNCTUATION: Byte = UCharacterEnums.ECharacterCategory.DASH_PUNCTUATION
        const val START_PUNCTUATION: Byte = UCharacterEnums.ECharacterCategory.START_PUNCTUATION
        const val END_PUNCTUATION: Byte = UCharacterEnums.ECharacterCategory.END_PUNCTUATION
        const val CONNECTOR_PUNCTUATION: Byte = UCharacterEnums.ECharacterCategory.CONNECTOR_PUNCTUATION
        const val OTHER_PUNCTUATION: Byte = UCharacterEnums.ECharacterCategory.OTHER_PUNCTUATION
        const val MATH_SYMBOL: Byte = UCharacterEnums.ECharacterCategory.MATH_SYMBOL
        const val CURRENCY_SYMBOL: Byte = UCharacterEnums.ECharacterCategory.CURRENCY_SYMBOL
        const val MODIFIER_SYMBOL: Byte = UCharacterEnums.ECharacterCategory.MODIFIER_SYMBOL
        const val OTHER_SYMBOL: Byte = UCharacterEnums.ECharacterCategory.OTHER_SYMBOL
        const val INITIAL_PUNCTUATION: Byte = UCharacterEnums.ECharacterCategory.INITIAL_PUNCTUATION
        const val INITIAL_QUOTE_PUNCTUATION: Byte = UCharacterEnums.ECharacterCategory.INITIAL_QUOTE_PUNCTUATION
        const val FINAL_PUNCTUATION: Byte = UCharacterEnums.ECharacterCategory.FINAL_PUNCTUATION
        const val FINAL_QUOTE_PUNCTUATION: Byte = UCharacterEnums.ECharacterCategory.FINAL_QUOTE_PUNCTUATION
        const val CHAR_CATEGORY_COUNT: Byte = UCharacterEnums.ECharacterCategory.CHAR_CATEGORY_COUNT
        const val LEFT_TO_RIGHT: Int = UCharacterEnums.ECharacterDirection.LEFT_TO_RIGHT
        const val DIRECTIONALITY_LEFT_TO_RIGHT: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_LEFT_TO_RIGHT
        const val RIGHT_TO_LEFT: Int = UCharacterEnums.ECharacterDirection.RIGHT_TO_LEFT
        const val DIRECTIONALITY_RIGHT_TO_LEFT: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_RIGHT_TO_LEFT
        const val EUROPEAN_NUMBER: Int = UCharacterEnums.ECharacterDirection.EUROPEAN_NUMBER
        const val DIRECTIONALITY_EUROPEAN_NUMBER: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_EUROPEAN_NUMBER
        const val EUROPEAN_NUMBER_SEPARATOR: Int = UCharacterEnums.ECharacterDirection.EUROPEAN_NUMBER_SEPARATOR
        const val DIRECTIONALITY_EUROPEAN_NUMBER_SEPARATOR: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_EUROPEAN_NUMBER_SEPARATOR
        const val EUROPEAN_NUMBER_TERMINATOR: Int = UCharacterEnums.ECharacterDirection.EUROPEAN_NUMBER_TERMINATOR
        const val DIRECTIONALITY_EUROPEAN_NUMBER_TERMINATOR: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_EUROPEAN_NUMBER_TERMINATOR
        const val ARABIC_NUMBER: Int = UCharacterEnums.ECharacterDirection.ARABIC_NUMBER
        const val DIRECTIONALITY_ARABIC_NUMBER: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_ARABIC_NUMBER
        const val COMMON_NUMBER_SEPARATOR: Int = UCharacterEnums.ECharacterDirection.COMMON_NUMBER_SEPARATOR
        const val DIRECTIONALITY_COMMON_NUMBER_SEPARATOR: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_COMMON_NUMBER_SEPARATOR
        const val BLOCK_SEPARATOR: Int = UCharacterEnums.ECharacterDirection.BLOCK_SEPARATOR
        const val DIRECTIONALITY_PARAGRAPH_SEPARATOR: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_PARAGRAPH_SEPARATOR
        const val SEGMENT_SEPARATOR: Int = UCharacterEnums.ECharacterDirection.SEGMENT_SEPARATOR
        const val DIRECTIONALITY_SEGMENT_SEPARATOR: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_SEGMENT_SEPARATOR
        const val WHITE_SPACE_NEUTRAL: Int = UCharacterEnums.ECharacterDirection.WHITE_SPACE_NEUTRAL
        const val DIRECTIONALITY_WHITESPACE: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_WHITESPACE
        const val OTHER_NEUTRAL: Int = UCharacterEnums.ECharacterDirection.OTHER_NEUTRAL
        const val DIRECTIONALITY_OTHER_NEUTRALS: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_OTHER_NEUTRALS
        const val LEFT_TO_RIGHT_EMBEDDING: Int = UCharacterEnums.ECharacterDirection.LEFT_TO_RIGHT_EMBEDDING
        const val DIRECTIONALITY_LEFT_TO_RIGHT_EMBEDDING: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_LEFT_TO_RIGHT_EMBEDDING
        const val LEFT_TO_RIGHT_OVERRIDE: Int = UCharacterEnums.ECharacterDirection.LEFT_TO_RIGHT_OVERRIDE
        const val DIRECTIONALITY_LEFT_TO_RIGHT_OVERRIDE: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_LEFT_TO_RIGHT_OVERRIDE
        const val RIGHT_TO_LEFT_ARABIC: Int = UCharacterEnums.ECharacterDirection.RIGHT_TO_LEFT_ARABIC
        const val DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC
        const val RIGHT_TO_LEFT_EMBEDDING: Int = UCharacterEnums.ECharacterDirection.RIGHT_TO_LEFT_EMBEDDING
        const val DIRECTIONALITY_RIGHT_TO_LEFT_EMBEDDING: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_RIGHT_TO_LEFT_EMBEDDING
        const val RIGHT_TO_LEFT_OVERRIDE: Int = UCharacterEnums.ECharacterDirection.RIGHT_TO_LEFT_OVERRIDE
        const val DIRECTIONALITY_RIGHT_TO_LEFT_OVERRIDE: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_RIGHT_TO_LEFT_OVERRIDE
        const val POP_DIRECTIONAL_FORMAT: Int = UCharacterEnums.ECharacterDirection.POP_DIRECTIONAL_FORMAT
        const val DIRECTIONALITY_POP_DIRECTIONAL_FORMAT: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_POP_DIRECTIONAL_FORMAT
        const val DIR_NON_SPACING_MARK: Int = UCharacterEnums.ECharacterDirection.DIR_NON_SPACING_MARK
        const val DIRECTIONALITY_NONSPACING_MARK: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_NONSPACING_MARK
        const val BOUNDARY_NEUTRAL: Int = UCharacterEnums.ECharacterDirection.BOUNDARY_NEUTRAL
        const val DIRECTIONALITY_BOUNDARY_NEUTRAL: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_BOUNDARY_NEUTRAL
        const val FIRST_STRONG_ISOLATE: Byte = UCharacterEnums.ECharacterDirection.FIRST_STRONG_ISOLATE
        const val LEFT_TO_RIGHT_ISOLATE: Byte = UCharacterEnums.ECharacterDirection.LEFT_TO_RIGHT_ISOLATE
        const val RIGHT_TO_LEFT_ISOLATE: Byte = UCharacterEnums.ECharacterDirection.RIGHT_TO_LEFT_ISOLATE
        const val POP_DIRECTIONAL_ISOLATE: Byte = UCharacterEnums.ECharacterDirection.POP_DIRECTIONAL_ISOLATE
        const val CHAR_DIRECTION_COUNT: Int = UCharacterEnums.ECharacterDirection.CHAR_DIRECTION_COUNT
        const val DIRECTIONALITY_UNDEFINED: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_UNDEFINED

        const val MIN_VALUE = 0
        const val MAX_VALUE = 0x10ffff
        const val SUPPLEMENTARY_MIN_VALUE = 0x10000
        const val REPLACEMENT_CHAR = 0xfffd
        const val NO_NUMERIC_VALUE = UCharacterProperty.NO_NUMERIC_VALUE
        const val MIN_RADIX = 2
        const val MAX_RADIX = 36

        const val MIN_HIGH_SURROGATE = '\ud800'
        const val MAX_HIGH_SURROGATE = '\udbff'
        const val MIN_LOW_SURROGATE = '\udc00'
        const val MAX_LOW_SURROGATE = '\udfff'
        const val MIN_SURROGATE = MIN_HIGH_SURROGATE
        const val MAX_SURROGATE = MAX_LOW_SURROGATE
        const val MIN_SUPPLEMENTARY_CODE_POINT = SUPPLEMENTARY_MIN_VALUE
        const val MAX_CODE_POINT = MAX_VALUE
        const val MIN_CODE_POINT = MIN_VALUE

        private val codePoints = UnicodeCodePoints(false)
        private val scalarValues = UnicodeCodePoints(true)
        fun allCodePoints(): IterableOfInt = codePoints
        fun allScalarValues(): IterableOfInt = scalarValues
        fun allCodePointsStream(): Sequence<Int> = codePoints.asSequence()
        fun allScalarValuesStream(): Sequence<Int> = scalarValues.asSequence()
        fun isValidCodePoint(cp: Int): Boolean = cp in MIN_CODE_POINT..MAX_CODE_POINT
        fun isScalarValue(cp: Int): Boolean = isValidCodePoint(cp) && cp !in 0xd800..0xdfff
        fun isNoncharacter(cp: Int): Boolean = cp in 0xfdd0..MAX_CODE_POINT && (cp <= 0xfdef || cp and 0xfffe == 0xfffe)
        fun isHighSurrogate(codePoint: Int): Boolean = UTF16.isLeadSurrogate(codePoint)
        fun isLowSurrogate(codePoint: Int): Boolean = UTF16.isTrailSurrogate(codePoint)
        fun isSurrogatePair(high: Int, low: Int): Boolean = isHighSurrogate(high) && isLowSurrogate(low)
        fun charCount(cp: Int): Int = if (cp >= MIN_SUPPLEMENTARY_CODE_POINT) 2 else 1
        fun toCodePoint(high: Int, low: Int): Int = ((high - 0xd800) shl 10) + low - 0xdc00 + 0x10000

        fun getCodePoint(lead: Int, trail: Int): Int {
            require(isSurrogatePair(lead, trail)) { "Not a valid surrogate pair" }
            return toCodePoint(lead, trail)
        }

        fun getCodePoint(char16: Char): Int {
            require(isLegal(char16.code)) { "Illegal codepoint" }
            return char16.code
        }

        fun codePointAt(seq: CharSequence, index: Int): Int {
            if (index !in seq.indices) throw IndexOutOfBoundsException()
            return forward(index, seq.length) { seq[it].code }
        }

        fun codePointAt(text: CharArray, index: Int): Int = codePointAt(text, index, text.size)
        fun codePointAt(text: CharArray, index: Int, limit: Int): Int {
            if (index < 0 || index >= limit || limit > text.size) throw IndexOutOfBoundsException()
            return forward(index, limit) { text[it].code }
        }

        // Unlike UTF16.charAt, these operations never look behind a forward cursor or ahead of a backward cursor.
        private inline fun forward(index: Int, limit: Int, at: (Int) -> Int): Int {
            val first = at(index)
            if (isHighSurrogate(first) && index + 1 < limit) {
                val second = at(index + 1)
                if (isLowSurrogate(second)) return toCodePoint(first, second)
            }
            return first
        }

        fun codePointBefore(seq: CharSequence, index: Int): Int {
            if (index <= 0 || index > seq.length) throw IndexOutOfBoundsException()
            return backward(index, 0) { seq[it].code }
        }

        fun codePointBefore(text: CharArray, index: Int): Int = codePointBefore(text, index, 0)
        fun codePointBefore(text: CharArray, index: Int, limit: Int): Int {
            if (limit < 0 || index <= limit || index > text.size) throw IndexOutOfBoundsException()
            return backward(index, limit) { text[it].code }
        }

        private inline fun backward(index: Int, start: Int, at: (Int) -> Int): Int {
            val last = at(index - 1)
            if (isLowSurrogate(last) && index - 1 > start) {
                val first = at(index - 2)
                if (isHighSurrogate(first)) return toCodePoint(first, last)
            }
            return last
        }

        fun toChars(cp: Int, dst: CharArray, dstIndex: Int): Int {
            require(isValidCodePoint(cp)) { "Not a valid Unicode code point: 0x${cp.toUInt().toString(16).uppercase()}" }
            val width = charCount(cp)
            if (dstIndex < 0 || dstIndex > dst.size - width) throw IndexOutOfBoundsException()
            if (width == 1) dst[dstIndex] = cp.toChar() else {
                dst[dstIndex] = UTF16.getLeadSurrogate(cp)
                dst[dstIndex + 1] = UTF16.getTrailSurrogate(cp)
            }
            return width
        }

        fun toChars(cp: Int): CharArray = CharArray(charCount(cp)).also { toChars(cp, it, 0) }

        fun codePointCount(text: CharSequence, start: Int, limit: Int): Int {
            if (start < 0 || limit < start || limit > text.length) throw IndexOutOfBoundsException(
                "start ($start) or limit ($limit) invalid or out of range 0, ${text.length}"
            )
            var count = 0
            var i = start
            while (i < limit) {
                i += charCount(forward(i, limit) { text[it].code })
                count++
            }
            return count
        }

        fun codePointCount(text: CharArray, start: Int, limit: Int): Int = UTF16.countCodePoint(text, start, limit)
        fun offsetByCodePoints(text: CharSequence, index: Int, codePointOffset: Int): Int =
            UTF16.moveCodePointOffset(text, index, codePointOffset)

        fun offsetByCodePoints(text: CharArray, start: Int, count: Int, index: Int, codePointOffset: Int): Int {
            if (start < 0 || count < 0 || start > text.size - count || index !in start..start + count) {
                throw IndexOutOfBoundsException("index ( $index) out of range $start, ${start + count} in array 0, ${text.size}")
            }
            return start + UTF16.moveCodePointOffset(text, start, start + count, index - start, codePointOffset)
        }

        fun forDigit(digit: Int, radix: Int): Char = when {
            radix !in MIN_RADIX..MAX_RADIX || digit !in 0 until radix -> '\u0000'
            digit < 10 -> '0' + digit
            else -> 'a' + (digit - 10)
        }

        // ICU4J casts to char before consulting java.lang.Character. JDK 25 uses Unicode 16.
        private fun javaIdentifierType(cp: Int): Int {
            val ch = cp and 0xffff
            return if (ch >= 0x80 && getAge(ch).major > 16) 0 else getType(ch)
        }

        private fun isJavaStartCategory(type: Int): Boolean = type in 1..5 || type == LETTER_NUMBER.toInt() ||
            type == CONNECTOR_PUNCTUATION.toInt() || type == CURRENCY_SYMBOL.toInt()

        fun isJavaIdentifierStart(cp: Int): Boolean = isJavaStartCategory(javaIdentifierType(cp))
        fun isJavaIdentifierPart(cp: Int): Boolean {
            val type = javaIdentifierType(cp)
            return isJavaStartCategory(type) || type == NON_SPACING_MARK.toInt() ||
                type == COMBINING_SPACING_MARK.toInt() || type == DECIMAL_DIGIT_NUMBER.toInt() ||
                isIdentifierIgnorable(cp and 0xffff)
        }

        @Deprecated("Use isJavaIdentifierStart") fun isJavaLetter(cp: Int): Boolean = isJavaIdentifierStart(cp)
        @Deprecated("Use isJavaIdentifierPart") fun isJavaLetterOrDigit(cp: Int): Boolean = isJavaIdentifierPart(cp)

        fun digit(ch: Int): Int = UCharacterProperty.INSTANCE.digit(ch)
        fun digit(ch: Int, radix: Int): Int {
            if (radix !in MIN_RADIX..MAX_RADIX) return -1
            var value = digit(ch)
            if (value < 0) value = UCharacterProperty.getEuropeanDigit(ch)
            return if (value < radix) value else -1
        }
        const val FOLD_CASE_DEFAULT = 0
        const val FOLD_CASE_EXCLUDE_SPECIAL_I = 1
        const val TITLECASE_NO_LOWERCASE = 0x100
        const val TITLECASE_NO_BREAK_ADJUSTMENT = 0x200
        fun toLowerCase(str: String?): String = toLowerCase(ULocale.getDefault(), str)
        fun toUpperCase(str: String?): String = toUpperCase(ULocale.getDefault(), str)
        fun toLowerCase(locale: ULocale?, str: String?): String = CaseMap.toLower().apply(locale, str)
        fun toUpperCase(locale: ULocale?, str: String?): String = CaseMap.toUpper().apply(locale, str)
        fun toTitleCase(str: String?, breakiter: BreakIterator?): String = toTitleCase(ULocale.getDefault(), str, breakiter, 0)
        fun toTitleCase(locale: ULocale?, str: String?, titleIter: BreakIterator?): String = toTitleCase(locale, str, titleIter, 0)
        fun toTitleCase(locale: ULocale?, str: String?, titleIter: BreakIterator?, options: Int): String =
            CaseMap.Title.withOptions(options).applyToString(locale, titleIter, str)
        fun toLowerCase(ch: Int): Int = UCaseProps.INSTANCE.tolower(ch)
        fun toUpperCase(ch: Int): Int = UCaseProps.INSTANCE.toupper(ch)
        fun toTitleCase(ch: Int): Int = UCaseProps.INSTANCE.totitle(ch)
        fun hasBinaryProperty(ch: Int, property: Int): Boolean = UCharacterProperty.INSTANCE.hasBinaryProperty(ch, property)
        fun hasBinaryProperty(s: CharSequence, property: Int): Boolean {
            if (s.length == 1) return hasBinaryProperty(s[0].code, property)
            if (s.length == 2) {
                val c = UTF16.charAt(s, 0)
                if (c > 0xffff) return hasBinaryProperty(c, property)
            }
            return property in UProperty.BASIC_EMOJI..UProperty.RGI_EMOJI && io.github.heapy.icu4k.impl.EmojiProps.INSTANCE.hasBinaryProperty(s, property)
        }
        fun isUAlphabetic(ch: Int): Boolean = hasBinaryProperty(ch, UProperty.ALPHABETIC)
        fun isULowercase(ch: Int): Boolean = hasBinaryProperty(ch, UProperty.LOWERCASE)
        fun isUUppercase(ch: Int): Boolean = hasBinaryProperty(ch, UProperty.UPPERCASE)
        fun isUWhiteSpace(ch: Int): Boolean = hasBinaryProperty(ch, UProperty.WHITE_SPACE)
        fun getNameIterator(): io.github.heapy.icu4k.util.ValueIterator = UCharacterNameIterator(io.github.heapy.icu4k.impl.UCharacterName.INSTANCE, io.github.heapy.icu4k.impl.UCharacterNameChoice.UNICODE_CHAR_NAME)
        fun getExtendedNameIterator(): io.github.heapy.icu4k.util.ValueIterator = UCharacterNameIterator(io.github.heapy.icu4k.impl.UCharacterName.INSTANCE, io.github.heapy.icu4k.impl.UCharacterNameChoice.EXTENDED_CHAR_NAME)
        @Deprecated("Unicode_1_Name has no values")
        fun getName1_0Iterator(): io.github.heapy.icu4k.util.ValueIterator = object : io.github.heapy.icu4k.util.ValueIterator {
            override fun next(element: io.github.heapy.icu4k.util.ValueIterator.Element): Boolean = false
            override fun reset() { }
            override fun setRange(start: Int, limit: Int) { }
        }
        fun getCharFromName(name: String?): Int = io.github.heapy.icu4k.impl.UCharacterName.INSTANCE.getCharFromName(io.github.heapy.icu4k.impl.UCharacterNameChoice.UNICODE_CHAR_NAME, name)
        fun getCharFromExtendedName(name: String?): Int = io.github.heapy.icu4k.impl.UCharacterName.INSTANCE.getCharFromName(io.github.heapy.icu4k.impl.UCharacterNameChoice.EXTENDED_CHAR_NAME, name)
        fun getCharFromNameAlias(name: String?): Int = io.github.heapy.icu4k.impl.UCharacterName.INSTANCE.getCharFromName(io.github.heapy.icu4k.impl.UCharacterNameChoice.CHAR_NAME_ALIAS, name)
        @Deprecated("Unicode_1_Name has no values")
        @Suppress("UNUSED_PARAMETER")
        fun getCharFromName1_0(name: String?): Int = -1
        fun getName(ch: Int): String? = io.github.heapy.icu4k.impl.UCharacterName.INSTANCE.getName(ch, io.github.heapy.icu4k.impl.UCharacterNameChoice.UNICODE_CHAR_NAME)
        fun getName(s: String, separator: String?): String? {
            if (s.length == 1) return getName(s[0].code)
            val out = StringBuilder()
            var i = 0
            while (i < s.length) {
                val cp = UTF16.charAt(s, i)
                if (i != 0) out.append(separator)
                out.append(getName(cp))
                i += UTF16.getCharCount(cp)
            }
            return out.toString()
        }
        fun getExtendedName(ch: Int): String? = io.github.heapy.icu4k.impl.UCharacterName.INSTANCE.getName(ch, io.github.heapy.icu4k.impl.UCharacterNameChoice.EXTENDED_CHAR_NAME)
        fun getNameAlias(ch: Int): String? = io.github.heapy.icu4k.impl.UCharacterName.INSTANCE.getName(ch, io.github.heapy.icu4k.impl.UCharacterNameChoice.CHAR_NAME_ALIAS)
        @Deprecated("Unicode_1_Name has no values")
        @Suppress("UNUSED_PARAMETER")
        fun getName1_0(ch: Int): String? = null
        @Deprecated("ISO_Comment has no values")
        @Suppress("UNUSED_PARAMETER")
        fun getISOComment(ch: Int): String? = null
        fun getCombiningClass(ch: Int): Int = io.github.heapy.icu4k.text.Normalizer2.getNFDInstance().getCombiningClass(ch)
        fun getIntPropertyValue(ch: Int, type: Int): Int = UCharacterProperty.INSTANCE.getIntPropertyValue(ch, type)
        /** All binary and enumerated properties have minimum zero, including undefined IDs. */
        @Suppress("UNUSED_PARAMETER")
        fun getIntPropertyMinValue(type: Int): Int = 0
        fun getIntPropertyMaxValue(type: Int): Int = UCharacterProperty.INSTANCE.getIntPropertyMaxValue(type)
        fun foldCase(ch: Int, options: Int): Int = UCaseProps.INSTANCE.fold(ch, options)
        fun foldCase(ch: Int, defaultMapping: Boolean): Int = foldCase(ch, if (defaultMapping) FOLD_CASE_DEFAULT else FOLD_CASE_EXCLUDE_SPECIAL_I)
        fun foldCase(str: String, options: Int): String = CaseMapImpl.fold(options, str)
        fun foldCase(str: String, defaultMapping: Boolean): String = foldCase(str, if (defaultMapping) FOLD_CASE_DEFAULT else FOLD_CASE_EXCLUDE_SPECIAL_I)
        /** The legacy Han numeral list is narrower than the Unicode numeric-value property. */
        fun getHanNumericValue(ch: Int): Int = when (ch) {
            0x3007, 0x96f6 -> 0
            0x4e00, 0x58f9 -> 1
            0x4e8c, 0x8cb3 -> 2
            0x4e09, 0x53c3 -> 3
            0x56db, 0x8086 -> 4
            0x4e94, 0x4f0d -> 5
            0x516d, 0x9678 -> 6
            0x4e03, 0x67d2 -> 7
            0x516b, 0x634c -> 8
            0x4e5d, 0x7396 -> 9
            0x5341, 0x62fe -> 10
            0x767e, 0x4f70 -> 100
            0x5343, 0x4edf -> 1000
            0x824c -> 10000
            0x5104 -> 100000000
            else -> -1
        }

        @Suppress("DEPRECATION")
        fun getStringPropertyValue(propertyEnum: Int, codepoint: Int, nameChoice: Int): String? = when (propertyEnum) {
            in UProperty.BINARY_START until UProperty.BINARY_LIMIT, in UProperty.INT_START until UProperty.INT_LIMIT ->
                getPropertyValueName(propertyEnum, getIntPropertyValue(codepoint, propertyEnum), nameChoice)
            UProperty.NUMERIC_VALUE -> javaCompatibleDoubleString(getUnicodeNumericValue(codepoint))
            UProperty.AGE -> getAge(codepoint).toString()
            UProperty.ISO_COMMENT -> getISOComment(codepoint)
            UProperty.BIDI_MIRRORING_GLYPH -> toString(getMirror(codepoint))
            UProperty.CASE_FOLDING, UProperty.SIMPLE_CASE_FOLDING -> toString(foldCase(codepoint, true))
            UProperty.LOWERCASE_MAPPING, UProperty.SIMPLE_LOWERCASE_MAPPING -> toString(toLowerCase(codepoint))
            UProperty.UPPERCASE_MAPPING, UProperty.SIMPLE_UPPERCASE_MAPPING -> toString(toUpperCase(codepoint))
            UProperty.TITLECASE_MAPPING, UProperty.SIMPLE_TITLECASE_MAPPING -> toString(toTitleCase(codepoint))
            UProperty.NAME -> getName(codepoint)
            UProperty.UNICODE_1_NAME -> getName1_0(codepoint)
            else -> throw IllegalArgumentException("Illegal Property Enum")
        }

        fun getNumericValue(ch: Int): Int = UCharacterProperty.INSTANCE.getNumericValue(ch)
        fun getUnicodeNumericValue(ch: Int): Double = UCharacterProperty.INSTANCE.getUnicodeNumericValue(ch)
        fun getType(ch: Int): Int = UCharacterProperty.INSTANCE.getType(ch)
        fun isDefined(ch: Int): Boolean = getType(ch) != 0
        fun isDigit(ch: Int): Boolean = getType(ch) == 9
        fun isISOControl(ch: Int): Boolean = ch in 0..0x9f && (ch <= 0x1f || ch >= 0x7f)
        fun isLetter(ch: Int): Boolean = getType(ch) in 1..5
        fun isLetterOrDigit(ch: Int): Boolean = getType(ch).let { it in 1..5 || it == 9 }
        fun isLowerCase(ch: Int): Boolean = getType(ch) == 2
        fun isUpperCase(ch: Int): Boolean = getType(ch) == 1
        fun isTitleCase(ch: Int): Boolean = getType(ch) == 3
        fun isWhitespace(ch: Int): Boolean =
            (isSpaceChar(ch) && ch != 0x00a0 && ch != 0x2007 && ch != 0x202f) || ch in 0x9..0xd || ch in 0x1c..0x1f
        fun isSpaceChar(ch: Int): Boolean = getType(ch) in 12..14
        fun isIdentifierIgnorable(ch: Int): Boolean = if (ch <= 0x9f) {
            isISOControl(ch) && ch !in 0x9..0xd && ch !in 0x1c..0x1f
        } else getType(ch) == 16
        fun isUnicodeIdentifierStart(ch: Int): Boolean = (UCharacterProperty.INSTANCE.getAdditional(ch, 1) and (1 shl 24)) != 0
        fun isUnicodeIdentifierPart(ch: Int): Boolean = (UCharacterProperty.INSTANCE.getAdditional(ch, 1) and (1 shl 25)) != 0
        @Deprecated("Deprecated in ICU; use isWhitespace or isSpaceChar as appropriate")
        fun isSpace(ch: Int): Boolean = ch == 0x20 || ch == 9 || ch == 10 || ch == 12 || ch == 13
        fun toString(ch: Int): String? = if (ch in MIN_VALUE..MAX_VALUE) UTF16.valueOf(ch) else null
        fun isSupplementary(ch: Int): Boolean = ch in SUPPLEMENTARY_MIN_VALUE..MAX_VALUE
        fun isSupplementaryCodePoint(cp: Int): Boolean = isSupplementary(cp)
        fun isBMP(ch: Int): Boolean = ch in 0..0xffff
        fun isPrintable(ch: Int): Boolean = getType(ch).let { it != 0 && it !in 15..18 }
        fun isBaseForm(ch: Int): Boolean = getType(ch) in 1..11
        fun getDirection(ch: Int): Int = UBiDiProps.INSTANCE.getClass(ch)
        fun getDirectionality(cp: Int): Byte = getDirection(cp).toByte()
        fun isMirrored(ch: Int): Boolean = UBiDiProps.INSTANCE.isMirrored(ch)
        fun getMirror(ch: Int): Int = UBiDiProps.INSTANCE.getMirror(ch)
        fun getBidiPairedBracket(c: Int): Int = UBiDiProps.INSTANCE.getPairedBracket(c)
        fun isLegal(ch: Int): Boolean = isScalarValue(ch) && !isNoncharacter(ch)
        fun isLegal(str: String): Boolean {
            var index = 0
            while (index < str.length) {
                val cp = UTF16.charAt(str, index)
                if (!isLegal(cp)) return false
                index += UTF16.getCharCount(cp)
            }
            return true
        }
        fun getUnicodeVersion(): VersionInfo = UCharacterProperty.INSTANCE.m_unicodeVersion_
        fun getAge(ch: Int): VersionInfo {
            require(ch in MIN_VALUE..MAX_VALUE) { "Codepoint out of bounds" }
            return UCharacterProperty.INSTANCE.getAge(ch)
        }
    }
}
