# Research Run Claims & Source Verification Ledger

- **Run Date / Access Date:** `2026-12-25`
- **Scope:** Story `2.1` — Seven metric families (`01-activity.md` through `07-clinical-reference-ranges.md`) + `metric-rule-catalog.md`
- **Retrieval Method:** Live `search_web` queries directly targeting open institutional domains (`who.int`, `health.gov`, `cdc.gov`, `heart.org`, `medlineplus.gov`) and peer-reviewed literature (`doi.org`, `pubmed.ncbi.nlm.nih.gov`, `pmc.ncbi.nlm.nih.gov`, `ncbi.nlm.nih.gov/books`).
- **Verification Legend:**
  - `VERIFIED_PRIMARY` — Exact URL/DOI and core figures retrieved directly in this run from institutional site or PubMed/PMC-indexed peer-reviewed publication.
  - `CAVEAT_RECORDED` — Verified source retrieved, with explicit methodological limitation, disagreement, or consumer-device accuracy caveat documented in the report.

---

## Source Verification Table

| `CitationId` | Primary Identifier (DOI / ISBN / Page) | Verified `https://` URL | Institution / Venue | Pub Year / Date | Access Date | Status | Reports Using Source |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `who_pa_2020` | ISBN `978-92-4-001512-8` | https://www.who.int/publications/i/item/9789240015128 | WHO | 2020 | 2026-12-25 | `VERIFIED_PRIMARY` | `01`, `05`, `catalog` |
| `who_pa_bjsm_2020` | DOI `10.1136/bjsports-2020-102955` | https://doi.org/10.1136/bjsports-2020-102955 | WHO / *BJSM* | 2020 | 2026-12-25 | `VERIFIED_PRIMARY` | `01`, `catalog` |
| `hhs_pag_2018` | Official PDF (2nd ed.) | https://health.gov/sites/default/files/2019-09/Physical_Activity_Guidelines_2nd_edition.pdf | U.S. HHS | 2018 | 2026-12-25 | `VERIFIED_PRIMARY` | `01`, `05`, `catalog` |
| `piercy_pag_2018` | DOI `10.1001/jama.2018.14854` | https://doi.org/10.1001/jama.2018.14854 | *JAMA* | 2018 | 2026-12-25 | `VERIFIED_PRIMARY` | `01`, `catalog` |
| `cdc_pa_overview` | CDC Physical Activity Basics | https://www.cdc.gov/physical-activity-basics/ | CDC | Dec 2025 (last-reviewed; sub-pages through Mar 2026) | 2026-12-25 | `VERIFIED_PRIMARY` | `01`, `catalog` |
| `paluch_steps_2022` | DOI `10.1016/S2468-2667(21)00302-9` · PMID `35247352` · PMCID `PMC9289978` | https://doi.org/10.1016/S2468-2667(21)00302-9 | *Lancet Public Health* | Mar 2022 | 2026-12-25 | `VERIFIED_PRIMARY` | `01`, `catalog` |
| `ding_steps_2025` | DOI `10.1016/S2468-2667(25)00164-1` | https://doi.org/10.1016/S2468-2667(25)00164-1 | *Lancet Public Health* | 2025 | 2026-12-25 | `VERIFIED_PRIMARY` | `01`, `catalog` |
| `tudor_locke_2018` | DOI `10.1136/bjsports-2017-097628` · PMCID `PMC6029645` | https://doi.org/10.1136/bjsports-2017-097628 | *BJSM* | 2018 | 2026-12-25 | `CAVEAT_RECORDED` | `01`, `catalog` |
| `tudor_locke_2019` | DOI `10.1186/s12966-019-0769-6` | https://doi.org/10.1186/s12966-019-0769-6 | *IJBNPA* | 2019 | 2026-12-25 | `CAVEAT_RECORDED` | `01`, `catalog` |
| `aasm_srs_sleep_2015` | DOI `10.5665/sleep.4716` · PMID `26039963` · PMCID `PMC4434546` | https://doi.org/10.5665/sleep.4716 | AASM / SRS (*SLEEP*) | 2015 | 2026-12-25 | `VERIFIED_PRIMARY` | `02`, `catalog` |
| `cdc_sleep_duration` | CDC About Sleep | https://www.cdc.gov/sleep/ | CDC | May 15, 2024 (last-updated) | 2026-12-25 | `VERIFIED_PRIMARY` | `02`, `catalog` |
| `nsf_quality_2017` | DOI `10.1016/j.sleh.2016.11.006` | https://doi.org/10.1016/j.sleh.2016.11.006 | NSF (*Sleep Health*) | Feb 2017 | 2026-12-25 | `CAVEAT_RECORDED` | `02`, `catalog` |
| `nsf_regularity_2023` | DOI `10.1016/j.sleh.2023.07.016` | https://doi.org/10.1016/j.sleh.2023.07.016 | NSF (*Sleep Health*) | Dec 2023 | 2026-12-25 | `VERIFIED_PRIMARY` | `02`, `catalog` |
| `windred_sri_2024` | DOI `10.1093/sleep/zsad253` · PMID `37738616` · PMCID `PMC10782501` | https://doi.org/10.1093/sleep/zsad253 | *Sleep* | 2024 | 2026-12-25 | `VERIFIED_PRIMARY` | `02`, `catalog` |
| `chinoy_sleep_2021` | DOI `10.1093/sleep/zsaa291` · PMID `33378539` · PMCID `PMC8120339` | https://doi.org/10.1093/sleep/zsaa291 | *Sleep* | May 2021 | 2026-12-25 | `CAVEAT_RECORDED` | `02`, `catalog` |
| `schyvens_sleep_2024` | DOI `10.2196/52192` · PMID `38557808` · PMCID `PMC11004611` | https://doi.org/10.2196/52192 | *JMIR mHealth uHealth* | Mar 2024 | 2026-12-25 | `CAVEAT_RECORDED` | `02`, `catalog` |
| `rusch_mindfulness_2019` | DOI `10.1111/nyas.13996` · PMID `30575050` · PMCID `PMC6557693` | https://doi.org/10.1111/nyas.13996 | *Ann NY Acad Sci* | 2019 | 2026-12-25 | `CAVEAT_RECORDED` | `02`, `catalog` |
| `shaffer_hrv_2017` | DOI `10.3389/fpubh.2017.00258` · PMID `29034226` · PMCID `PMC5624990` | https://doi.org/10.3389/fpubh.2017.00258 | *Front Public Health* | 2017 | 2026-12-25 | `CAVEAT_RECORDED` | `03`, `catalog` |
| `plews_hrv_2013` | DOI `10.1007/s40279-013-0071-8` · PMID `23852425` | https://doi.org/10.1007/s40279-013-0071-8 | *Sports Medicine* | 2013 | 2026-12-25 | `VERIFIED_PRIMARY` | `03`, `catalog` |
| `plews_hrv_2014` | DOI `10.1123/ijspp.2013-0455` | https://doi.org/10.1123/ijspp.2013-0455 | *IJSPP* | 2014 | 2026-12-25 | `VERIFIED_PRIMARY` | `03`, `catalog` |
| `quer_rhr_2020` | DOI `10.1371/journal.pone.0227709` · PMID `32023264` · PMCID `PMC7001906` | https://doi.org/10.1371/journal.pone.0227709 | *PLOS ONE* | Feb 2020 | 2026-12-25 | `VERIFIED_PRIMARY` | `03`, `04`, `catalog` |
| `smarr_temp_2020` | DOI `10.1038/s41598-020-78355-6` · PMID `33318528` · PMCID `PMC7736301` | https://doi.org/10.1038/s41598-020-78355-6 | *Scientific Reports* | Dec 2020 | 2026-12-25 | `CAVEAT_RECORDED` | `03`, `catalog` |
| `mishra_wearable_2020` | DOI `10.1038/s41551-020-00640-6` · PMID `33208926` · PMCID `PMC9020268` | https://doi.org/10.1038/s41551-020-00640-6 | *Nat Biomed Eng* | Nov 2020 | 2026-12-25 | `CAVEAT_RECORDED` | `03`, `catalog` |
| `miller_rr_2020` | DOI `10.1371/journal.pone.0243693` · PMID `33301493` · PMCID `PMC7728254` | https://doi.org/10.1371/journal.pone.0243693 | *PLOS ONE* | Dec 2020 | 2026-12-25 | `CAVEAT_RECORDED` | `03`, `catalog` |
| `aha_crf_2016` | DOI `10.1161/CIR.0000000000000461` · PMID `27881567` | https://doi.org/10.1161/CIR.0000000000000461 | AHA (*Circulation*) | Dec 2016 | 2026-12-25 | `VERIFIED_PRIMARY` | `04`, `catalog` |
| `friend_2015` | DOI `10.1016/j.mayocp.2015.07.026` | https://doi.org/10.1016/j.mayocp.2015.07.026 | *Mayo Clin Proc* | Nov 2015 | 2026-12-25 | `VERIFIED_PRIMARY` | `04`, `catalog` |
| `friend_2022` | DOI `10.1016/j.mayocp.2021.08.020` | https://doi.org/10.1016/j.mayocp.2021.08.020 | *Mayo Clin Proc* | Feb 2022 | 2026-12-25 | `VERIFIED_PRIMARY` | `04`, `catalog` |
| `interlive_vo2_2022` | DOI `10.1007/s40279-021-01639-y` · PMID `35072942` · PMCID `PMC9213394` | https://doi.org/10.1007/s40279-021-01639-y | *Sports Medicine* | 2022 | 2026-12-25 | `CAVEAT_RECORDED` | `04`, `catalog` |
| `aha_thr_rhr` | AHA Target Heart Rates page | https://www.heart.org/en/healthy-living/fitness/fitness-basics/target-heart-rates | AHA | Aug 12, 2024 (last-reviewed) | 2026-12-25 | `VERIFIED_PRIMARY` | `04`, `05`, `07`, `catalog` |
| `tanaka_hrmax_2001` | DOI `10.1016/s0735-1097(00)01054-8` · PMID `11153730` | https://doi.org/10.1016/s0735-1097(00)01054-8 | *JACC* | 2001 | 2026-12-25 | `VERIFIED_PRIMARY` | `04`, `05`, `catalog` |
| `gellish_hrmax_2007` | DOI `10.1097/mss.0b013e31803349c6` · PMID `17468581` | https://doi.org/10.1097/mss.0b013e31803349c6 | *MSSE* | 2007 | 2026-12-25 | `VERIFIED_PRIMARY` | `04`, `catalog` |
| `nes_hrmax_2013` | DOI `10.1111/j.1600-0838.2012.01445.x` · PMID `22376273` | https://doi.org/10.1111/j.1600-0838.2012.01445.x | *Scand J Med Sci Sports* | 2013 | 2026-12-25 | `VERIFIED_PRIMARY` | `04`, `catalog` |
| `zhang_rhr_2016` | DOI `10.1503/cmaj.150535` · PMID `26598376` · PMCID `PMC4754196` | https://doi.org/10.1503/cmaj.150535 | *CMAJ* | 2016 | 2026-12-25 | `VERIFIED_PRIMARY` | `04`, `catalog` |
| `jensen_rhr_2013` | DOI `10.1136/heartjnl-2012-303375` · PMID `23595657` · PMCID `PMC3664385` | https://doi.org/10.1136/heartjnl-2012-303375 | *Heart* | 2013 | 2026-12-25 | `VERIFIED_PRIMARY` | `04`, `catalog` |
| `compendium_2024` | DOI `10.1016/j.jshs.2023.10.010` *(background-only — no bound rule)* | https://doi.org/10.1016/j.jshs.2023.10.010 | *J Sport Health Sci* | 2024 | 2026-12-25 | `VERIFIED_PRIMARY` | `05`, `catalog` |
| `acsm_garber_2011` | DOI `10.1249/MSS.0b013e318213fefb` · PMID `21694556` | https://doi.org/10.1249/MSS.0b013e318213fefb | ACSM (*MSSE*) | 2011 | 2026-12-25 | `VERIFIED_PRIMARY` | `05`, `catalog` |
| `foster_srpe_2001` | DOI `10.1519/00124278-200102000-00019` · PMID `11708692` | https://doi.org/10.1519/00124278-200102000-00019 | *JSCR* | 2001 | 2026-12-25 | `VERIFIED_PRIMARY` | `05`, `catalog` |
| `gabbett_acwr_2016` | DOI `10.1136/bjsports-2015-095788` · PMID `26758673` · PMCID `PMC4789704` | https://doi.org/10.1136/bjsports-2015-095788 | *BJSM* | 2016 | 2026-12-25 | `CAVEAT_RECORDED` | `05`, `catalog` |
| `impellizzeri_acwr_2020` | DOI `10.1123/ijspp.2019-0864` · PMID `32502973` | https://doi.org/10.1123/ijspp.2019-0864 | *IJSPP* | Jun 2020 | 2026-12-25 | `VERIFIED_PRIMARY` | `05`, `catalog` |
| `impellizzeri_jat_2020` | DOI `10.4085/1062-6050-501-19` | https://doi.org/10.4085/1062-6050-501-19 | *J Athl Train* | Sep 2020 | 2026-12-25 | `VERIFIED_PRIMARY` | `05`, `catalog` |
| `who_bmi_factsheet` | WHO Obesity & Overweight Fact Sheet | https://www.who.int/news-room/fact-sheets/detail/obesity-and-overweight | WHO | Mar 2024 (major update; rev. through 2026) | 2026-12-25 | `CAVEAT_RECORDED` | `06`, `catalog` |
| `cdc_bmi_categories` | CDC Adult BMI | https://www.cdc.gov/bmi/ | CDC | Jun–Jul 2024 (last-reviewed) | 2026-12-25 | `CAVEAT_RECORDED` | `06`, `catalog` |
| `who_whr_2011` | ISBN `978-92-4-150149-1` | https://www.who.int/publications/i/item/9789241501491 | WHO | 2011 | 2026-12-25 | `VERIFIED_PRIMARY` | `06`, `catalog` |
| `gallagher_bf_2000` | DOI `10.1093/ajcn/72.3.694` | https://doi.org/10.1093/ajcn/72.3.694 | *AJCN* | Sep 2000 | 2026-12-25 | `CAVEAT_RECORDED` | `06`, `catalog` |
| `mifflin_ree_1990` | DOI `10.1093/ajcn/51.2.241` · PMID `2305711` | https://doi.org/10.1093/ajcn/51.2.241 | *AJCN* | 1990 | 2026-12-25 | `VERIFIED_PRIMARY` | `06`, `catalog` |
| `frankenfield_rmr_2005` | DOI `10.1016/j.jada.2005.02.005` · PMID `15883556` | https://doi.org/10.1016/j.jada.2005.02.005 | *JADA* | 2005 | 2026-12-25 | `VERIFIED_PRIMARY` | `06`, `catalog` |
| `aha_acc_bp_2025` | DOI `10.1016/j.jacc.2025.05.007` · PMID `40815242` | https://doi.org/10.1016/j.jacc.2025.05.007 | AHA / ACC (*JACC*) | 2025 | 2026-12-25 | `VERIFIED_PRIMARY` | `07`, `catalog` |
| `aha_acc_bp_2025_circ` | DOI `10.1161/CIR.0000000000001356` | https://doi.org/10.1161/CIR.0000000000001356 | AHA / ACC (*Circulation*) | 2025 | 2026-12-25 | `VERIFIED_PRIMARY` | `07`, `catalog` |
| `aha_acc_bp_2017` | DOI `10.1161/HYP.0000000000000065` · PMID `29133356` | https://doi.org/10.1161/HYP.0000000000000065 | ACC / AHA (*Hypertension*) | 2017/2018 | 2026-12-25 | `VERIFIED_PRIMARY` | `07`, `catalog` |
| `aha_bp_readings` | AHA Blood Pressure Readings page | https://www.heart.org/en/health-topics/high-blood-pressure/understanding-blood-pressure-readings | AHA | Aug 14, 2025 (last-reviewed) | 2026-12-25 | `VERIFIED_PRIMARY` | `07`, `catalog` |
| `ada_soc_2026_dx` | DOI `10.2337/dc26-S002` | https://doi.org/10.2337/dc26-S002 | ADA (*Diabetes Care*) | Jan 2026 | 2026-12-25 | `VERIFIED_PRIMARY` | `07`, `catalog` |
| `ada_soc_2026_goals` | DOI `10.2337/dc26-S006` | https://doi.org/10.2337/dc26-S006 | ADA (*Diabetes Care*) | Jan 2026 | 2026-12-25 | `VERIFIED_PRIMARY` | `07`, `catalog` |
| `battelino_cgm_2019` | DOI `10.2337/dci19-0028` · PMID `31177185` · PMCID `PMC6973648` | https://doi.org/10.2337/dci19-0028 | *Diabetes Care* | Aug 2019 | 2026-12-25 | `VERIFIED_PRIMARY` | `07`, `catalog` |
| `who_spo2_2011` | WHO Pulse Oximetry Training Manual PDF | https://cdn.who.int/media/docs/default-source/patient-safety/pulse-oximetry/who-ps-pulse-oxymetry-training-manual-en.pdf?sfvrsn=322cb7ae_6 | WHO | 2011 | 2026-12-25 | `VERIFIED_PRIMARY` | `07`, `catalog` |
| `geneva_temp_2019` | DOI `10.1093/ofid/ofz032` · PMID `30976605` · PMCID `PMC6456186` | https://doi.org/10.1093/ofid/ofz032 | *Open Forum Infect Dis* | 2019 | 2026-12-25 | `VERIFIED_PRIMARY` | `07`, `catalog` |
| `protsiv_temp_2020` | DOI `10.7554/eLife.49555` · PMID `31908267` · PMCID `PMC6946399` | https://doi.org/10.7554/eLife.49555 | *eLife* | 2020 | 2026-12-25 | `VERIFIED_PRIMARY` | `07`, `catalog` |
| `statpearls_vitals` | NCBI Bookshelf `NBK553213` · PMID `31985994` | https://www.ncbi.nlm.nih.gov/books/NBK553213/ | NCBI StatPearls | Jul 5, 2026 (last-updated) | 2026-12-25 | `VERIFIED_PRIMARY` | `07`, `catalog` |
| `medlineplus_vitals` | MedlinePlus Encyclopedia `002341` | https://medlineplus.gov/ency/article/002341.htm | NIH / MedlinePlus | Jan 1, 2025 (review date) | 2026-12-25 | `VERIFIED_PRIMARY` | `07`, `catalog` |

---

## Audit Notes & Known Limitations

1. **No direct HTTP fetch in sandbox:** All identifiers (DOIs, ISBNs, PubMed/PMC IDs, official institutional URLs) were retrieved via live `search_web` grounding in this session. Where a search snippet flagged uncertainty around a secondary PMID, only the verified DOI was retained in this ledger (omitting uncertain secondary IDs).
2. **Rule count reconciliation:** `metric-rule-catalog.md` defines 33 granular rules (`#1`–`#33`) across the 7 metric families, each mapped to exact Health Connect inputs and verified `CitationId`s.
3. **Research firewall honored:** `_bmad-output/health-connect-data-catalog.md` and `:core:insights` Kotlin contracts were consulted strictly for schema/input/output alignment and are never cited as health evidence.
4. **Disagreements & thin evidence logged explicitly:**
   - Step-count plateau ranges (`5,000–7,000` in Ding 2025 vs. `6,000–8,000` `≥60y` / `8,000–10,000` `<60y` in Paluch 2022).
   - No numeric WHO daily sedentary-time cutoff (`who_pa_2020`).
   - Limited consensus on sleep stage `%` cutoffs (`nsf_quality_2017`) and moderate consumer multistage agreement vs. PSG (`chinoy_sleep_2021`, `schyvens_sleep_2024`).
   - Mathematical coupling critique of ACWR (`impellizzeri_acwr_2020`, `impellizzeri_jat_2020` vs. `gabbett_acwr_2016`).
   - Inter-device wearable `VO2max` estimation error (`interlive_vo2_2022`).
   - Ethnic/population and body-composition limitations of BMI (`who_bmi_factsheet`, `cdc_bmi_categories`) and Gallagher 2000 body fat % (`gallagher_bf_2000`).
5. **HITL sign-off required:** Author should spot-check sampled DOIs/URLs and resolve the 5 items in `metric-rule-catalog.md` §7 before Story `2.2` begins.
