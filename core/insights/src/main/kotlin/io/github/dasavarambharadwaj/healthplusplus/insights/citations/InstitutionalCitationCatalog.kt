package io.github.dasavarambharadwaj.healthplusplus.insights.citations

/**
 * Approved catalog of 66 open institutional citations backing Story 2.2 and Epic 12 insight rules
 * (`INV-3`, `metric-rule-catalog.md` §4, Epic 12 verified DOIs).
 */
object InstitutionalCitationCatalog {

    val WHO_PA_2020 = CitationId("who_pa_2020")
    val WHO_PA_BJSM_2020 = CitationId("who_pa_bjsm_2020")
    val HHS_PAG_2018 = CitationId("hhs_pag_2018")
    val PIERCY_PAG_2018 = CitationId("piercy_pag_2018")
    val CDC_PA_OVERVIEW = CitationId("cdc_pa_overview")
    val PALUCH_STEPS_2022 = CitationId("paluch_steps_2022")
    val DING_STEPS_2025 = CitationId("ding_steps_2025")
    val TUDOR_LOCKE_2018 = CitationId("tudor_locke_2018")
    val TUDOR_LOCKE_2019 = CitationId("tudor_locke_2019")
    val AASM_SRS_SLEEP_2015 = CitationId("aasm_srs_sleep_2015")
    val CDC_SLEEP_DURATION = CitationId("cdc_sleep_duration")
    val NSF_QUALITY_2017 = CitationId("nsf_quality_2017")
    val NSF_REGULARITY_2023 = CitationId("nsf_regularity_2023")
    val WINDRED_SRI_2024 = CitationId("windred_sri_2024")
    val CHINOY_SLEEP_2021 = CitationId("chinoy_sleep_2021")
    val SCHYVENS_SLEEP_2024 = CitationId("schyvens_sleep_2024")
    val RUSCH_MINDFULNESS_2019 = CitationId("rusch_mindfulness_2019")
    val SHAFFER_HRV_2017 = CitationId("shaffer_hrv_2017")
    val PLEWS_HRV_2013 = CitationId("plews_hrv_2013")
    val PLEWS_HRV_2014 = CitationId("plews_hrv_2014")
    val QUER_RHR_2020 = CitationId("quer_rhr_2020")
    val SMARR_TEMP_2020 = CitationId("smarr_temp_2020")
    val MISHRA_WEARABLE_2020 = CitationId("mishra_wearable_2020")
    val MILLER_RR_2020 = CitationId("miller_rr_2020")
    val AHA_CRF_2016 = CitationId("aha_crf_2016")
    val FRIEND_2015 = CitationId("friend_2015")
    val FRIEND_2022 = CitationId("friend_2022")
    val INTERLIVE_VO2_2022 = CitationId("interlive_vo2_2022")
    val AHA_THR_RHR = CitationId("aha_thr_rhr")
    val TANAKA_HRMAX_2001 = CitationId("tanaka_hrmax_2001")
    val GELLISH_HRMAX_2007 = CitationId("gellish_hrmax_2007")
    val NES_HRMAX_2013 = CitationId("nes_hrmax_2013")
    val ZHANG_RHR_2016 = CitationId("zhang_rhr_2016")
    val JENSEN_RHR_2013 = CitationId("jensen_rhr_2013")
    val COMPENDIUM_2024 = CitationId("compendium_2024")
    val ACSM_GARBER_2011 = CitationId("acsm_garber_2011")
    val FOSTER_SRPE_2001 = CitationId("foster_srpe_2001")
    val GABBETT_ACWR_2016 = CitationId("gabbett_acwr_2016")
    val IMPELLIZZERI_ACWR_2020 = CitationId("impellizzeri_acwr_2020")
    val IMPELLIZZERI_JAT_2020 = CitationId("impellizzeri_jat_2020")
    val WHO_BMI_FACTSHEET = CitationId("who_bmi_factsheet")
    val CDC_BMI_CATEGORIES = CitationId("cdc_bmi_categories")
    val WHO_WHR_2011 = CitationId("who_whr_2011")
    val GALLAGHER_BF_2000 = CitationId("gallagher_bf_2000")
    val MIFFLIN_REE_1990 = CitationId("mifflin_ree_1990")
    val FRANKENFIELD_RMR_2005 = CitationId("frankenfield_rmr_2005")
    val AHA_ACC_BP_2025 = CitationId("aha_acc_bp_2025")
    val AHA_ACC_BP_2025_CIRC = CitationId("aha_acc_bp_2025_circ")
    val AHA_ACC_BP_2017 = CitationId("aha_acc_bp_2017")
    val AHA_BP_READINGS = CitationId("aha_bp_readings")
    val ADA_SOC_2026_DX = CitationId("ada_soc_2026_dx")
    val ADA_SOC_2026_GOALS = CitationId("ada_soc_2026_goals")
    val BATTELINO_CGM_2019 = CitationId("battelino_cgm_2019")
    val WHO_SPO2_2011 = CitationId("who_spo2_2011")
    val GENEVA_TEMP_2019 = CitationId("geneva_temp_2019")
    val PROTSIV_TEMP_2020 = CitationId("protsiv_temp_2020")
    val STATPEARLS_VITALS = CitationId("statpearls_vitals")
    val MEDLINEPLUS_VITALS = CitationId("medlineplus_vitals")
    // Epic 12 extended open-science citations
    val COLE_HRR_1999 = CitationId("cole_hrr_1999")
    val BEN_DOV_HR_DIP_2007 = CitationId("ben_dov_hr_dip_2007")
    val BUYSSE_SATED_2014 = CitationId("buysse_sated_2014")
    val MORTON_BANISTER_1990 = CitationId("morton_banister_1990")
    val HELLARD_BANISTER_2006 = CitationId("hellard_banister_2006")
    val FOSTER_MONOTONY_1998 = CitationId("foster_monotony_1998")
    val NES_HUNT_2011 = CitationId("nes_hunt_2011")
    val UTH_VO2MAX_2004 = CitationId("uth_vo2max_2004")

    private val entries: List<InstitutionalCitation> = listOf(
        InstitutionalCitation(
            id = WHO_PA_2020,
            title = "WHO guidelines on physical activity and sedentary behaviour",
            institution = "World Health Organization (WHO)",
            referenceYear = 2020,
            referenceUrl = "https://www.who.int/publications/i/item/9789240015128",
        ),
        InstitutionalCitation(
            id = WHO_PA_BJSM_2020,
            title = "World Health Organization 2020 guidelines on physical activity and sedentary behaviour (BJSM summary)",
            institution = "World Health Organization / BJSM",
            referenceYear = 2020,
            referenceUrl = "https://doi.org/10.1136/bjsports-2020-102955",
        ),
        InstitutionalCitation(
            id = HHS_PAG_2018,
            title = "Physical Activity Guidelines for Americans, 2nd edition",
            institution = "U.S. Department of Health and Human Services (HHS)",
            referenceYear = 2018,
            referenceUrl = "https://health.gov/sites/default/files/2019-09/Physical_Activity_Guidelines_2nd_edition.pdf",
        ),
        InstitutionalCitation(
            id = PIERCY_PAG_2018,
            title = "The Physical Activity Guidelines for Americans (Piercy et al.)",
            institution = "JAMA",
            referenceYear = 2018,
            referenceUrl = "https://doi.org/10.1001/jama.2018.14854",
        ),
        InstitutionalCitation(
            id = CDC_PA_OVERVIEW,
            title = "Adult Activity: An Overview (Physical Activity Basics)",
            institution = "Centers for Disease Control and Prevention (CDC)",
            referenceYear = 2025,
            referenceUrl = "https://www.cdc.gov/physical-activity-basics/",
        ),
        InstitutionalCitation(
            id = PALUCH_STEPS_2022,
            title = "Daily steps and all-cause mortality: a meta-analysis of 15 international cohorts (Paluch et al.)",
            institution = "The Lancet Public Health",
            referenceYear = 2022,
            referenceUrl = "https://doi.org/10.1016/S2468-2667(21)00302-9",
        ),
        InstitutionalCitation(
            id = DING_STEPS_2025,
            title = "Daily steps and health outcomes in adults: a systematic review and dose-response meta-analysis (Ding et al.)",
            institution = "The Lancet Public Health",
            referenceYear = 2025,
            referenceUrl = "https://doi.org/10.1016/S2468-2667(25)00164-1",
        ),
        InstitutionalCitation(
            id = TUDOR_LOCKE_2018,
            title = "How fast is fast enough? Walking cadence (steps/min) as a practical estimate of intensity in adults",
            institution = "British Journal of Sports Medicine",
            referenceYear = 2018,
            referenceUrl = "https://doi.org/10.1136/bjsports-2017-097628",
        ),
        InstitutionalCitation(
            id = TUDOR_LOCKE_2019,
            title = "Walking cadence (steps/min) and intensity in 21–40 year olds: CADENCE-adults",
            institution = "IJBNPA",
            referenceYear = 2019,
            referenceUrl = "https://doi.org/10.1186/s12966-019-0769-6",
        ),
        InstitutionalCitation(
            id = AASM_SRS_SLEEP_2015,
            title = "Recommended Amount of Sleep for a Healthy Adult: Joint Consensus Statement (Watson et al.)",
            institution = "AASM / Sleep Research Society",
            referenceYear = 2015,
            referenceUrl = "https://doi.org/10.5665/sleep.4716",
        ),
        InstitutionalCitation(
            id = CDC_SLEEP_DURATION,
            title = "About Sleep — Recommended Sleep Duration by Age",
            institution = "Centers for Disease Control and Prevention (CDC)",
            referenceYear = 2024,
            referenceUrl = "https://www.cdc.gov/sleep/",
        ),
        InstitutionalCitation(
            id = NSF_QUALITY_2017,
            title = "National Sleep Foundation's sleep quality recommendations: first report (Ohayon et al.)",
            institution = "National Sleep Foundation / Sleep Health",
            referenceYear = 2017,
            referenceUrl = "https://doi.org/10.1016/j.sleh.2016.11.006",
        ),
        InstitutionalCitation(
            id = NSF_REGULARITY_2023,
            title = "The importance of sleep regularity: National Sleep Foundation consensus statement (Sletten et al.)",
            institution = "National Sleep Foundation / Sleep Health",
            referenceYear = 2023,
            referenceUrl = "https://doi.org/10.1016/j.sleh.2023.07.016",
        ),
        InstitutionalCitation(
            id = WINDRED_SRI_2024,
            title = "Sleep regularity is a stronger predictor of mortality risk than sleep duration (Windred et al.)",
            institution = "Sleep",
            referenceYear = 2024,
            referenceUrl = "https://doi.org/10.1093/sleep/zsad253",
        ),
        InstitutionalCitation(
            id = CHINOY_SLEEP_2021,
            title = "Performance of seven consumer sleep-tracking devices compared with polysomnography (Chinoy et al.)",
            institution = "Sleep",
            referenceYear = 2021,
            referenceUrl = "https://doi.org/10.1093/sleep/zsaa291",
        ),
        InstitutionalCitation(
            id = SCHYVENS_SLEEP_2024,
            title = "Accuracy of Fitbit Charge 4, Garmin Vivosmart 4, and WHOOP Versus Polysomnography (Schyvens et al.)",
            institution = "JMIR mHealth and uHealth",
            referenceYear = 2024,
            referenceUrl = "https://doi.org/10.2196/52192",
        ),
        InstitutionalCitation(
            id = RUSCH_MINDFULNESS_2019,
            title = "The effect of mindfulness meditation on sleep quality: meta-analysis of RCTs (Rusch et al.)",
            institution = "Annals of the New York Academy of Sciences",
            referenceYear = 2019,
            referenceUrl = "https://doi.org/10.1111/nyas.13996",
        ),
        InstitutionalCitation(
            id = SHAFFER_HRV_2017,
            title = "An Overview of Heart Rate Variability Metrics and Norms (Shaffer & Ginsberg)",
            institution = "Frontiers in Public Health",
            referenceYear = 2017,
            referenceUrl = "https://doi.org/10.3389/fpubh.2017.00258",
        ),
        InstitutionalCitation(
            id = PLEWS_HRV_2013,
            title = "Training adaptation and heart rate variability in elite endurance athletes (Plews et al.)",
            institution = "Sports Medicine",
            referenceYear = 2013,
            referenceUrl = "https://doi.org/10.1007/s40279-013-0071-8",
        ),
        InstitutionalCitation(
            id = PLEWS_HRV_2014,
            title = "Monitoring training with heart-rate variability: how much compliance is needed? (Plews et al.)",
            institution = "IJSPP",
            referenceYear = 2014,
            referenceUrl = "https://doi.org/10.1123/ijspp.2013-0455",
        ),
        InstitutionalCitation(
            id = QUER_RHR_2020,
            title = "Inter- and intraindividual variability in daily resting heart rate (Quer et al.)",
            institution = "PLOS ONE (Scripps Research)",
            referenceYear = 2020,
            referenceUrl = "https://doi.org/10.1371/journal.pone.0227709",
        ),
        InstitutionalCitation(
            id = SMARR_TEMP_2020,
            title = "Feasibility of continuous fever monitoring using wearable devices (Smarr et al.)",
            institution = "Scientific Reports",
            referenceYear = 2020,
            referenceUrl = "https://doi.org/10.1038/s41598-020-78355-6",
        ),
        InstitutionalCitation(
            id = MISHRA_WEARABLE_2020,
            title = "Pre-symptomatic detection of COVID-19 from smartwatch data (Mishra et al.)",
            institution = "Nature Biomedical Engineering",
            referenceYear = 2020,
            referenceUrl = "https://doi.org/10.1038/s41551-020-00640-6",
        ),
        InstitutionalCitation(
            id = MILLER_RR_2020,
            title = "Analyzing changes in respiratory rate to predict risk of COVID-19 infection (Miller et al.)",
            institution = "PLOS ONE",
            referenceYear = 2020,
            referenceUrl = "https://doi.org/10.1371/journal.pone.0243693",
        ),
        InstitutionalCitation(
            id = AHA_CRF_2016,
            title = "Importance of Assessing Cardiorespiratory Fitness in Clinical Practice (Ross et al.)",
            institution = "American Heart Association / Circulation",
            referenceYear = 2016,
            referenceUrl = "https://doi.org/10.1161/CIR.0000000000000461",
        ),
        InstitutionalCitation(
            id = FRIEND_2015,
            title = "Reference Standards for CRF Measured With CPET: FRIEND (Kaminsky et al.)",
            institution = "Mayo Clinic Proceedings",
            referenceYear = 2015,
            referenceUrl = "https://doi.org/10.1016/j.mayocp.2015.07.026",
        ),
        InstitutionalCitation(
            id = FRIEND_2022,
            title = "Updated Reference Standards for CRF Measured with CPET: FRIEND (Kaminsky et al.)",
            institution = "Mayo Clinic Proceedings",
            referenceYear = 2022,
            referenceUrl = "https://doi.org/10.1016/j.mayocp.2021.08.020",
        ),
        InstitutionalCitation(
            id = INTERLIVE_VO2_2022,
            title = "Validity of Estimating VO2max by Consumer Wearables: INTERLIVE Network (Molina-Garcia et al.)",
            institution = "Sports Medicine",
            referenceYear = 2022,
            referenceUrl = "https://doi.org/10.1007/s40279-021-01639-y",
        ),
        InstitutionalCitation(
            id = AHA_THR_RHR,
            title = "Target Heart Rates Chart & Resting Heart Rate Guidance",
            institution = "American Heart Association (AHA)",
            referenceYear = 2024,
            referenceUrl = "https://www.heart.org/en/healthy-living/fitness/fitness-basics/target-heart-rates",
        ),
        InstitutionalCitation(
            id = TANAKA_HRMAX_2001,
            title = "Age-predicted maximal heart rate revisited (Tanaka et al.)",
            institution = "JACC",
            referenceYear = 2001,
            referenceUrl = "https://doi.org/10.1016/s0735-1097(00)01054-8",
        ),
        InstitutionalCitation(
            id = GELLISH_HRMAX_2007,
            title = "Longitudinal modeling of age and maximal heart rate (Gellish et al.)",
            institution = "Medicine & Science in Sports & Exercise",
            referenceYear = 2007,
            referenceUrl = "https://doi.org/10.1097/mss.0b013e31803349c6",
        ),
        InstitutionalCitation(
            id = NES_HRMAX_2013,
            title = "Age-predicted maximal heart rate: HUNT fitness study (Nes et al.)",
            institution = "Scand J Med Sci Sports",
            referenceYear = 2013,
            referenceUrl = "https://doi.org/10.1111/j.1600-0838.2012.01445.x",
        ),
        InstitutionalCitation(
            id = ZHANG_RHR_2016,
            title = "Resting heart rate and all-cause and cardiovascular mortality: meta-analysis (Zhang et al.)",
            institution = "CMAJ",
            referenceYear = 2016,
            referenceUrl = "https://doi.org/10.1503/cmaj.150535",
        ),
        InstitutionalCitation(
            id = JENSEN_RHR_2013,
            title = "Elevated resting heart rate, physical fitness and mortality: Copenhagen Male Study (Jensen et al.)",
            institution = "Heart",
            referenceYear = 2013,
            referenceUrl = "https://doi.org/10.1136/heartjnl-2012-303375",
        ),
        InstitutionalCitation(
            id = COMPENDIUM_2024,
            title = "2024 Adult Compendium of Physical Activities (Herrmann et al.)",
            institution = "Journal of Sport and Health Science",
            referenceYear = 2024,
            referenceUrl = "https://doi.org/10.1016/j.jshs.2023.10.010",
        ),
        InstitutionalCitation(
            id = ACSM_GARBER_2011,
            title = "Quantity and Quality of Exercise: ACSM Position Stand (Garber et al.)",
            institution = "ACSM / MSSE",
            referenceYear = 2011,
            referenceUrl = "https://doi.org/10.1249/MSS.0b013e318213fefb",
        ),
        InstitutionalCitation(
            id = FOSTER_SRPE_2001,
            title = "A new approach to monitoring exercise training (Foster et al.)",
            institution = "JSCR",
            referenceYear = 2001,
            referenceUrl = "https://doi.org/10.1519/00124278-200102000-00019",
        ),
        InstitutionalCitation(
            id = GABBETT_ACWR_2016,
            title = "The training-injury prevention paradox (Gabbett)",
            institution = "British Journal of Sports Medicine",
            referenceYear = 2016,
            referenceUrl = "https://doi.org/10.1136/bjsports-2015-095788",
        ),
        InstitutionalCitation(
            id = IMPELLIZZERI_ACWR_2020,
            title = "Acute:Chronic Workload Ratio: Conceptual Issues and Pitfalls (Impellizzeri et al.)",
            institution = "IJSPP",
            referenceYear = 2020,
            referenceUrl = "https://doi.org/10.1123/ijspp.2019-0864",
        ),
        InstitutionalCitation(
            id = IMPELLIZZERI_JAT_2020,
            title = "Training Load and Injury Prevention, Part 2: Pitfalls (Impellizzeri et al.)",
            institution = "Journal of Athletic Training",
            referenceYear = 2020,
            referenceUrl = "https://doi.org/10.4085/1062-6050-501-19",
        ),
        InstitutionalCitation(
            id = WHO_BMI_FACTSHEET,
            title = "Obesity and Overweight Fact Sheet (Adult BMI Classification)",
            institution = "World Health Organization (WHO)",
            referenceYear = 2024,
            referenceUrl = "https://www.who.int/news-room/fact-sheets/detail/obesity-and-overweight",
        ),
        InstitutionalCitation(
            id = CDC_BMI_CATEGORIES,
            title = "Body Mass Index (BMI) — Adult Categories & Limitations",
            institution = "Centers for Disease Control and Prevention (CDC)",
            referenceYear = 2024,
            referenceUrl = "https://www.cdc.gov/bmi/",
        ),
        InstitutionalCitation(
            id = WHO_WHR_2011,
            title = "Waist circumference and waist-hip ratio: report of a WHO expert consultation",
            institution = "World Health Organization (WHO)",
            referenceYear = 2011,
            referenceUrl = "https://www.who.int/publications/i/item/9789241501491",
        ),
        InstitutionalCitation(
            id = GALLAGHER_BF_2000,
            title = "Healthy percentage body fat ranges (Gallagher et al.)",
            institution = "AJCN",
            referenceYear = 2000,
            referenceUrl = "https://doi.org/10.1093/ajcn/72.3.694",
        ),
        InstitutionalCitation(
            id = MIFFLIN_REE_1990,
            title = "New predictive equation for resting energy expenditure (Mifflin et al.)",
            institution = "AJCN",
            referenceYear = 1990,
            referenceUrl = "https://doi.org/10.1093/ajcn/51.2.241",
        ),
        InstitutionalCitation(
            id = FRANKENFIELD_RMR_2005,
            title = "Comparison of predictive equations for resting metabolic rate (Frankenfield et al.)",
            institution = "JADA",
            referenceYear = 2005,
            referenceUrl = "https://doi.org/10.1016/j.jada.2005.02.005",
        ),
        InstitutionalCitation(
            id = AHA_ACC_BP_2025,
            title = "2025 AHA/ACC Guideline for High Blood Pressure in Adults (JACC)",
            institution = "AHA / ACC",
            referenceYear = 2025,
            referenceUrl = "https://doi.org/10.1016/j.jacc.2025.05.007",
        ),
        InstitutionalCitation(
            id = AHA_ACC_BP_2025_CIRC,
            title = "2025 AHA/ACC Guideline for High Blood Pressure in Adults (Circulation)",
            institution = "AHA / ACC",
            referenceYear = 2025,
            referenceUrl = "https://doi.org/10.1161/CIR.0000000000001356",
        ),
        InstitutionalCitation(
            id = AHA_ACC_BP_2017,
            title = "2017 ACC/AHA Guideline for High Blood Pressure in Adults (Whelton et al.)",
            institution = "ACC / AHA",
            referenceYear = 2017,
            referenceUrl = "https://doi.org/10.1161/HYP.0000000000000065",
        ),
        InstitutionalCitation(
            id = AHA_BP_READINGS,
            title = "Understanding Blood Pressure Readings",
            institution = "American Heart Association (AHA)",
            referenceYear = 2025,
            referenceUrl = "https://www.heart.org/en/health-topics/high-blood-pressure/understanding-blood-pressure-readings",
        ),
        InstitutionalCitation(
            id = ADA_SOC_2026_DX,
            title = "2. Diagnosis and Classification of Diabetes: Standards of Care—2026",
            institution = "American Diabetes Association (ADA)",
            referenceYear = 2026,
            referenceUrl = "https://doi.org/10.2337/dc26-S002",
        ),
        InstitutionalCitation(
            id = ADA_SOC_2026_GOALS,
            title = "6. Glycemic Goals, Hypoglycemia, and Hyperglycemic Crises—2026",
            institution = "American Diabetes Association (ADA)",
            referenceYear = 2026,
            referenceUrl = "https://doi.org/10.2337/dc26-S006",
        ),
        InstitutionalCitation(
            id = BATTELINO_CGM_2019,
            title = "Clinical Targets for CGM Data Interpretation (Battelino et al.)",
            institution = "Diabetes Care",
            referenceYear = 2019,
            referenceUrl = "https://doi.org/10.2337/dci19-0028",
        ),
        InstitutionalCitation(
            id = WHO_SPO2_2011,
            title = "Pulse Oximetry Training Manual",
            institution = "World Health Organization (WHO)",
            referenceYear = 2011,
            referenceUrl = "https://cdn.who.int/media/docs/default-source/patient-safety/pulse-oximetry/who-ps-pulse-oxymetry-training-manual-en.pdf?sfvrsn=322cb7ae_6",
        ),
        InstitutionalCitation(
            id = GENEVA_TEMP_2019,
            title = "Normal Body Temperature: A Systematic Review (Geneva et al.)",
            institution = "Open Forum Infectious Diseases",
            referenceYear = 2019,
            referenceUrl = "https://doi.org/10.1093/ofid/ofz032",
        ),
        InstitutionalCitation(
            id = PROTSIV_TEMP_2020,
            title = "Decreasing human body temperature in the US (Protsiv et al.)",
            institution = "eLife",
            referenceYear = 2020,
            referenceUrl = "https://doi.org/10.7554/eLife.49555",
        ),
        InstitutionalCitation(
            id = STATPEARLS_VITALS,
            title = "Vital Sign Assessment (Sapra et al.; updated Kareem et al.)",
            institution = "NCBI StatPearls",
            referenceYear = 2026,
            referenceUrl = "https://www.ncbi.nlm.nih.gov/books/NBK553213/",
        ),
        InstitutionalCitation(
            id = MEDLINEPLUS_VITALS,
            title = "Vital Signs (Medical Encyclopedia)",
            institution = "NIH / MedlinePlus",
            referenceYear = 2025,
            referenceUrl = "https://medlineplus.gov/ency/article/002341.htm",
        ),
        InstitutionalCitation(
            id = COLE_HRR_1999,
            title = "Heart-Rate Recovery Immediately after Exercise as a Predictor of Mortality (Cole et al.)",
            institution = "New England Journal of Medicine",
            referenceYear = 1999,
            referenceUrl = "https://doi.org/10.1056/NEJM199910283411804",
        ),
        InstitutionalCitation(
            id = BEN_DOV_HR_DIP_2007,
            title = "Blunted heart rate dip during sleep and all-cause mortality (Ben-Dov et al.)",
            institution = "Archives of Internal Medicine",
            referenceYear = 2007,
            referenceUrl = "https://doi.org/10.1001/archinte.167.19.2109",
        ),
        InstitutionalCitation(
            id = BUYSSE_SATED_2014,
            title = "Sleep health: can we define it? Does it matter? (Buysse; SATED / Ru-SATED)",
            institution = "Sleep",
            referenceYear = 2014,
            referenceUrl = "https://doi.org/10.5665/sleep.3298",
        ),
        InstitutionalCitation(
            id = MORTON_BANISTER_1990,
            title = "Modeling human performance in running (Morton, Fitz-Clarke & Banister)",
            institution = "Journal of Applied Physiology",
            referenceYear = 1990,
            referenceUrl = "https://doi.org/10.1152/jappl.1990.69.3.1171",
        ),
        InstitutionalCitation(
            id = HELLARD_BANISTER_2006,
            title = "Assessing the limitations of the Banister model in monitoring training (Hellard et al.)",
            institution = "Journal of Sports Sciences",
            referenceYear = 2006,
            referenceUrl = "https://doi.org/10.1080/02640410500244697",
        ),
        InstitutionalCitation(
            id = FOSTER_MONOTONY_1998,
            title = "Monitoring training in athletes with reference to overtraining syndrome (Foster)",
            institution = "Medicine & Science in Sports & Exercise",
            referenceYear = 1998,
            referenceUrl = "https://doi.org/10.1097/00005768-199807000-00023",
        ),
        InstitutionalCitation(
            id = NES_HUNT_2011,
            title = "Estimating VO2peak from a nonexercise prediction model: the HUNT Study, Norway (Nes et al.)",
            institution = "Medicine & Science in Sports & Exercise",
            referenceYear = 2011,
            referenceUrl = "https://doi.org/10.1249/MSS.0b013e31821d3f6f",
        ),
        InstitutionalCitation(
            id = UTH_VO2MAX_2004,
            title = "Estimation of VO2max from the ratio between HRmax and HRrest (Uth et al.)",
            institution = "European Journal of Applied Physiology",
            referenceYear = 2004,
            referenceUrl = "https://doi.org/10.1007/s00421-003-0988-y",
        ),
    )

    private val index: Map<CitationId, InstitutionalCitation> = entries.associateBy { it.id }

    init {
        require(index.size == entries.size) { "Duplicate CitationId detected in InstitutionalCitationCatalog" }
    }

    val size: Int get() = entries.size

    fun all(): List<InstitutionalCitation> = entries

    fun allIds(): Set<CitationId> = index.keys

    fun byId(id: CitationId): InstitutionalCitation? = index[id]

    fun requireById(id: CitationId): InstitutionalCitation =
        index[id] ?: throw NoSuchElementException("Unknown CitationId: ${id.value}")
}
