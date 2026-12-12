package tj.suluki.irfoni.data.content

/**
 * Duas and zikrs whose text is from the Quran: id → "surah:ayah" references, so the
 * listen bar can also play a real reciter. Formats: "2:255", "2:285-286", "112-114" (whole surahs).
 */
val QuranRefs: Map<String, String> = mapOf(
    "sh_ayat_shifa" to "9:14,10:57,16:69,17:82,26:80,41:44",
    "sh_ayyub" to "21:83",
    "ku_musa_faqir" to "28:24",
    "ku_talaq23" to "65:2-3",
    "rz_sharh" to "20:25-28",
    "hf_kursi" to "2:255",
    "nm_kursi" to "2:255",
    "hf_baqara_end" to "2:285-286",
    "hf_muawwidhat" to "112-114",
    "hf_tumor_note" to "17:82",
    "ls_luqman" to "31:16",
    "ls_istirja" to "2:156",
    "ch_crying_note" to "113-114",
    "rq_muminun" to "23:97-98",
    "rq_saffat" to "37:1-7",
    "rq_set" to "1,2:255,2:285-286,112-114",
    "im_la_tuzigh" to "3:8",
    "im_sidq" to "17:80",
    "il_zidni" to "20:114",
    "nm_atina" to "2:201",
    "kh_taqabbal" to "2:127-128",
    "kh_subhana_rabbika" to "37:180-182",
    "sf_markab" to "11:41",
    "ot_walidayn" to "17:24",
    "kb_mulk" to "67",
    "z_hasbunallah" to "3:173",
    "dua_yunus" to "21:87",
    "dua_bayah" to "48:10",
    "dua_rabita" to "9:119",
    "dua_maghlub" to "54:10",
    "sb_hasbi7" to "9:129",
)

/** Namaz steps that are Quran recitation, keyed by the step's number prefix. */
val NamazStepRefs: Map<String, String> = mapOf(
    "4." to "1",
    "5." to "112",
    "11." to "14:40-41",
)
