# FIDS_AFTTAB source audit

Scope: readable text files under D:/GitHub. Generated builds, dependencies, logs and tests are excluded from business-use evidence. Column inventory is based on three local entity mappings, not Oracle metadata.

- Field references are inferred from SQL aliases, Java accessor names and literal XSL mappings. Alias reuse and DTO accessors can yield false positives. Dynamic mappings can yield false negatives.
- Query candidates include unqualified names and derived queries and require manual attribution.
- ORM entity loads/saves and SELECT * may still reference columns with no field-level match.

| Project | Field-level matches | Additional query candidates | Entity columns |
|---|---:|---:|---:|
| iFIMSConnect | 150 | 0 | 655 |
| FIDSDataServices | 48 | 41 | 0 |
| xmids_backend | 42 | 8 | 654 |
| isscore-backend | 36 | 0 | 655 |
| ISSReport-backend | 31 | 1 | 0 |
| staffpage_old | 0 | 0 | 0 |

staffpage_old references similarly named DAO classes. No direct table reference was found in its source. isscore-frontend references flight data through the API/store. API Testing contains request collections.

## Per-project lists
### iFIMSConnect

**Field references:** ACGT, ACT3, ACT5, ACTI, ACZT, ADID, AEGT, AEZT, AGHT, AIBT, AIRB, ALC2, ALC3, AOBT, ARDT, ARZT, ASAT, ASBT, ASRT, ATOT, AURN, AXOT, B1BA, B1BS, B1EA, B1ES, B2BA, B2BS, B2EA, B2ES, BAGN, BAGS, BAGW, BBFA, BLT1, BLT2, BOAC, CDAT, CGOT, CKIT, CSGN, CTOT, DCD1, DCD2, DELD, DES3, DES4, DOOA, DOOD, ECZT, EEZT, EOBT, ERZT, ETDI, ETOD, ETOT, EXOT, FCAL, FLDA, FLNO, FLNS, FLTI, FLTN, FPLD, FTYP, GA1B, GA1E, GA1X, GA1Y, GA2B, GA2E, GA2X, GA2Y, GD1B, GD1E, GD1X, GD1Y, GD2B, GD2E, GD2X, GD2Y, GTA1, GTA2, GTD1, GTD2, HDLL, HOPO, IFRD, JCNT, JFNO, LSTU, MAIL, MTOW, NOSE, NXTI, OFBL, ORG3, ORG4, PABA, PABS, PAEA, PAES, PAID, PAX1, PAX2, PAX3, PAXF, PAXI, PAXT, PDBA, PDBS, PDEA, PDES, PRFL, PSTA, PSTD, REGN, REM1, REMP, RKEY, ROUTE, RTOT, RTYP, RWYD, SIBT, SLOT, SOBT, SSRC, STAT, STOA, STOD, STOT, STYP, TIFA, TIFD, TOBC, TOBT, TRKN, TRMD, TSAT, TTOT, TTYP, URNO, USEC, USEU, VIA3, VIA4, VIAL, VIAN, VIPD

**Additional query candidates:** 

### FIDSDataServices

**Field references:** ACT3, ACT5, ADID, AIBT, ALC2, ALC3, ALDT, AOBT, ATOT, B1EA, B2EA, BAE1, BAE2, BAS1, BAS2, BLT1, BLT2, DES3, DES4, DIVR, EIBT, EOBT, ETOA, ETOD, FLNO, FTYP, GD1Y, GD2Y, GTA1, GTA2, GTD1, GTD2, HOPO, JFNO, LAND, ORG3, ORG4, PSTA, PSTD, REGN, REM2, REMP, SIBT, SOBT, STEV, TTYP, URNO, VIAL

**Additional query candidates:** ACGT, AEGT, ASAT, ASBT, ASRT, ATTT, B1BA, B1BS, B1ES, B2BA, B2BS, B2ES, BOAC, BOAO, CKIF, CKIT, CSGN, CTOT, ELDT, ENRC, ETOT, ETTT, FCAL, FLTI, FLTN, GD1X, GD2X, JCNT, MTOW, MTTT, REM1, RWYA, RWYD, STTT, STYP, TLDT, TMOA, TOBT, TSAT, TTOT, VIAN

### xmids_backend

**Field references:** ADID, AIBT, ALC2, ASBT, ATOT, BAE1, BAE2, BAS1, BAS2, BLT1, BLT2, BOAO, CSGN, DES4, EOBT, ETOA, ETOD, FCAL, FLNO, FTYP, GD1X, GD1Y, GD2X, GD2Y, GTD1, GTD2, HOPO, JFNO, LAND, ORG3, ORG4, REMP, SIBT, SOBT, STOA, STOD, TIFA, TOBT, TSAT, TTYP, URNO, VIAL

**Additional query candidates:** AIRB, CKIF, CKIT, FLTI, OFBL, ONBL, REM2, VIA3

### isscore-backend

**Field references:** ACT5, ADID, ALC2, ALC3, BLT1, BLT2, DES3, EIBT, EOBT, EXT1, FLNO, FLTI, FTYP, GTA1, GTA2, GTD1, GTD2, HOPO, JCNT, JFNO, MTOW, ORG3, PSTA, PSTD, REGN, REM1, RKEY, ROUTE, SIBT, SOBT, TTYP, URNO, VIA3, VIA4, VIAL, VIAN

**Additional query candidates:** 

### ISSReport-backend

**Field references:** ACGT, ACT5, ADID, AIBT, ALC3, ALDT, AOBT, ARDT, ASBT, ATOT, CSGN, CTOT, DES3, EIBT, EOBT, FLNO, FLTI, FTYP, HOPO, ORG3, PSTA, PSTD, REGN, RKEY, SIBT, SOBT, TIFD, TOBT, TSAT, TTYP, URNO

**Additional query candidates:** ROUTE

### staffpage_old

**Field references:** None

**Additional query candidates:** 

## Columns without matches

Of the 655 columns mapped in local entities, 481 had neither a field-level match nor a query candidate in this scan.

ACDC, ACGS, ACGU, ACIS, ACOR, ACZU, ADCN, ADE3, ADE4, ADER, ADHO, ADIS, ADIT, ADIU, AEBT, AEGS, AEGU, AETD, AETT, AEZU, AIBD, AIBG, AIBM, AIBN, AIBR, AIBU, AIRA, AIRD, AIRE, AIRU, ALDA, ALDD, ALDF, ALDM, ALDN, ALDR, ALDU, ANNX, AOBD, AOBG, AOBM, AOBN, AOBR, AOBS, AOBU, AOOB, APEA, APET, APEU, ARZS, ARZU, ASAA, ASAU, ASRA, ASRU, ASTD, ASTN, ASTT, ATOA, ATOD, ATOF, ATOM, ATON, ATOR, ATOU, ATOW, ATRF, ATRN, AXIT, B1FP, B2FP, B3BA, B3BS, B3EA, B3ES, B3FP, BAA1, BAA2, BAA3, BAA4, BAA5, BAAA, BABS, BAC1, BAC2, BAC3, BAC4, BAC5, BAC6, BADU, BAE3, BAE4, BAE5, BAE6, BAEA, BAG0, BALG, BALS, BAMA, BAO1, BAO2, BAO3, BAO4, BAO5, BAO6, BAOI, BAS3, BAS4, BAS5, BAS6, BAST, BAZ1, BAZ2, BAZ3, BAZ4, BAZ5, BAZ6, BBAA, BDDT, BGDS, BGDT, BGDU, BLT3, BLTO, BPAC, BPAO, CHAA, CHAB, CHAD, CHF1, CHF2, CHFU, CHGI, CHO1, CHO2, CHOF, CHON, CHOU, CHT3, CNAL, CNCR, CNNO, COBY, CONF, CROW, CTOA, CTOD, CTOF, CTOS, CTOU, CTR1, CTR2, CXBA, CXBG, CXBT, CXPA, CXPT, CXPX, CXTA, CXUA, CXUD, CXUT, CXXR, DDLF, DDLR, DELA, DEPN, DICE, DIHO, DL1U, DL4U, DQCS, DSSF, DTD1, DTD2, DWAU, ECZS, ECZU, EDIS, EDIT, EDIU, EETD, EETT, EEZS, EEZU, EIBD, EIBE, EIBG, EIBM, EIBN, EIBR, EIBS, EIBU, EIBX, ELDA, ELDF, ELDM, ELDN, ELDR, ELDS, ELDU, ENTY, EOBD, EOBF, EOBG, EOBM, EOBN, EOBP, EOBR, EOBS, EOBU, EOBW, ERZS, ERZU, ESBB, ESBS, ESBT, ESBU, ETAA, ETAC, ETAE, ETAI, ETAS, ETAU, ETDA, ETDC, ETDE, ETDS, ETDU, ETOM, ETON, ETOS, ETOU, ETTA, ETTE, ETTS, ETTU, EXDR, EXIT, EXSD, EXT2, FAOG, FBL1, FBL2, FBLR, FCLS, FDAT, FDUR, FGA1, FGA2, FGAR, FGD1, FGD2, FGDR, FINN, FKEY, FLTC, FLTO, FLUT, FPAR, FPDR, FPLA, FPLF, FPSA, FPSD, FREA, FRED, FU01, FU02, FU03, FU04, FU05, FWR1, FWR2, GA1F, GA2F, GAST, GD1F, GD2F, GDST, GOAF, HACA, HACG, HACI, HACL, HADL, HALF, HAMM, HANG, HAPX, HARA, HDAG, HTYP, IFRA, IROL, IRTM, ISKD, ISRE, ISTA, LNDA, LNDD, LNDU, MACL, MAGT, MAOC, MAST, MING, MOPA, NADS, NFES, NOSI, OFBD, OFBS, OFBU, OFLB, OFLC, OFLM, ONBD, ONBE, ONBS, ONBU, PAFP, PALB, PALL, PALN, PALP, PAXB, PAXE, PCOM, PDFP, PFNO, PFRB, PGD1, PGD2, PRMC, PRMK, PRMS, PRMU, PTOB, RACO, RDPD, RDTO, REGI, RESC, RESP, RFCR, ROID, ROTA, ROUT, RREQ, RRMK, RSTA, RSTD, RTCR, RTOS, RTOW, SACG, SACZ, SADI, SAEG, SAET, SAEZ, SAIB, SALD, SAOB, SAPE, SARZ, SASA, SASR, SAST, SATO, SBGD, SCTO, SEAS, SECZ, SEDI, SEET, SEEZ, SEIB, SELD, SEOB, SERZ, SESB, SETO, SETT, SFIF, SFIN, SIDR, SKEY, SLDT, SLOU, SNDT, SOOB, SRTO, STAA, STAB, STAD, STAR, STCF, STCN, STEA, STED, STHT, STLA, STLD, STOB, STOF, STON, STSA, STSL, STTM, STTO, STTY, SUTI, SXBG, SXPX, SXUD, T1BA, T1BS, T1EA, T1ES, T2BA, T2BS, T2EA, T2ES, TBE1, TBE2, TBS1, TBS2, TCCI, TET1, TET2, TGA1, TGA2, TGD1, TGD2, TISA, TISD, TLDA, TLDD, TLDR, TLDU, TMAA, TMAU, TMB1, TMB2, TMB3, TOB1, TOB2, TOB3, TOBI, TOBM, TOBS, TOBU, TRB1, TRB2, TRMA, TSAA, TSAS, TSAU, TTB1, TTB2, TTOA, TTOS, TTOU, TWR1, VCNT, VERS, VIPA, VSUP, W1BA, W1BS, W1EA, W1ES, W2BA, W2BS, W2EA, W2ES, WR1F, WRO1, WRO2

## Per-file evidence

| Project | Column | Source file |
|---|---|---|
| iFIMSConnect | ACGT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | ACT3 | src/main/java/sf/sfis/ifimsconnect/service/FidsCcatabService.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | ACT5 | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | ACTI | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | ACZT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | ADID | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | AEGT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | AEZT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | AGHT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | AIBT | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | AIRB | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | ALC2 | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | ALC3 | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | AOBT | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | ARDT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | ARZT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | ASAT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | ASBT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | ASRT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | ATOT | src/main/java/sf/sfis/ifimsconnect/service/FidsGateHistoryService.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | AURN | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | AXOT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | B1BA | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | B1BS | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | B1EA | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | B1ES | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | B2BA | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | B2BS | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | B2EA | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | B2ES | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | BAGN | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | BAGS | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | BAGW | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | BBFA | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | BLT1 | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | BLT2 | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | BOAC | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | CDAT | src/main/java/sf/sfis/ifimsconnect/service/FidsCcatabService.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | CGOT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | CKIT | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/service/FidsCcatabService.java |
| iFIMSConnect | CSGN | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | CTOT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | DCD1 | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | DCD2 | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | DELD | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | DES3 | src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | DES4 | src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | DOOA | src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | DOOD | src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | ECZT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | EEZT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | EOBT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | ERZT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | ETDI | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | ETOD | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | ETOT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | EXOT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | FCAL | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | FLDA | src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | FLNO | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/service/FidsBayHistoryService.java, src/main/java/sf/sfis/ifimsconnect/service/FidsCcatabService.java, src/main/java/sf/sfis/ifimsconnect/service/FidsGateHistoryService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | FLNS | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | FLTI | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | FLTN | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | FPLD | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | FTYP | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | GA1B | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | GA1E | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | GA1X | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | GA1Y | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | GA2B | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | GA2E | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | GA2X | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | GA2Y | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | GD1B | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | GD1E | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | GD1X | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | GD1Y | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | GD2B | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | GD2E | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | GD2X | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | GD2Y | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | GTA1 | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | GTA2 | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java |
| iFIMSConnect | GTD1 | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/service/FidsGateHistoryService.java |
| iFIMSConnect | GTD2 | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/service/FidsGateHistoryService.java |
| iFIMSConnect | HDLL | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | HOPO | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/service/FidsBayHistoryService.java, src/main/java/sf/sfis/ifimsconnect/service/FidsCcatabService.java, src/main/java/sf/sfis/ifimsconnect/service/FidsGateHistoryService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | IFRD | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | JCNT | src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | JFNO | src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | LSTU | src/main/java/sf/sfis/ifimsconnect/service/FidsCcatabService.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | MAIL | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | MTOW | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | NOSE | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | NXTI | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | OFBL | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | ORG3 | src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | ORG4 | src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | PABA | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | PABS | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | PAEA | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | PAES | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | PAID | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | PAX1 | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | PAX2 | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | PAX3 | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | PAXF | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | PAXI | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | PAXT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | PDBA | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | PDBS | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | PDEA | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | PDES | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | PRFL | src/main/java/sf/sfis/ifimsconnect/service/FidsCcatabService.java |
| iFIMSConnect | PSTA | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/service/FidsBayHistoryService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | PSTD | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/service/FidsBayHistoryService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | REGN | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | REM1 | src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | REMP | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/service/FidsFinalcallHistoryService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | RKEY | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | ROUTE | src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | RTOT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | RTYP | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | RWYD | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | SIBT | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | SLOT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | SOBT | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/service/FidsGateHistoryService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | SSRC | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | STAT | src/main/java/sf/sfis/ifimsconnect/service/FidsCcatabService.java |
| iFIMSConnect | STOA | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | STOD | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/service/FidsCcatabService.java, src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | STOT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | STYP | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | TIFA | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | TIFD | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | TOBC | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | TOBT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | TRKN | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | TRMD | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | TSAT | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | TTOT | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | TTYP | src/main/resources/fids_afttab.xsl |
| iFIMSConnect | URNO | src/main/java/sf/sfis/ifimsconnect/service/ESBResponseService.java, src/main/java/sf/sfis/ifimsconnect/service/FidsBayHistoryService.java, src/main/java/sf/sfis/ifimsconnect/service/FidsCcatabService.java, src/main/java/sf/sfis/ifimsconnect/service/FidsFinalcallHistoryService.java, src/main/java/sf/sfis/ifimsconnect/service/FidsGateHistoryService.java, src/main/java/sf/sfis/ifimsconnect/service/FidsPermitFlightService.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | USEC | src/main/java/sf/sfis/ifimsconnect/service/FidsCcatabService.java |
| iFIMSConnect | USEU | src/main/java/sf/sfis/ifimsconnect/service/FidsCcatabService.java, src/main/resources/fids_afttab.xsl |
| iFIMSConnect | VIA3 | src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | VIA4 | src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | VIAL | src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | VIAN | src/main/java/sf/sfis/ifimsconnect/utility/TranformFidsAfttab.java |
| iFIMSConnect | VIPD | src/main/resources/fids_afttab.xsl |
| FIDSDataServices | ACT3 | src/main/resources/sql/staff.sql |
| FIDSDataServices | ACT5 | src/main/resources/sql/staff.sql |
| FIDSDataServices | ADID | src/main/resources/sql/arrival.sql, src/main/resources/sql/counter-codeshare-batch.sql, src/main/resources/sql/counter-dedicated.sql, src/main/resources/sql/departure.sql, src/main/resources/sql/gate-change-times.sql, src/main/resources/sql/gate-display-change-history.sql, src/main/resources/sql/staff.sql |
| FIDSDataServices | AIBT | src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql |
| FIDSDataServices | ALC2 | src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql, src/main/resources/sql/counter-codeshare-batch.sql, src/main/resources/sql/counter-dedicated.sql, src/main/resources/sql/departure.sql, src/main/resources/sql/gate-display-change-history.sql, src/main/resources/sql/gate.sql, src/main/resources/sql/staff.sql |
| FIDSDataServices | ALC3 | src/main/resources/sql/arrival.sql, src/main/resources/sql/counter-codeshare-batch.sql, src/main/resources/sql/staff.sql |
| FIDSDataServices | ALDT | src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql |
| FIDSDataServices | AOBT | src/main/resources/sql/counter-dedicated.sql, src/main/resources/sql/departure.sql, src/main/resources/sql/gate.sql |
| FIDSDataServices | ATOT | src/main/resources/sql/departure.sql, src/main/resources/sql/gate-display-change-history.sql, src/main/resources/sql/gate.sql |
| FIDSDataServices | B1EA | src/main/resources/sql/arrival.sql |
| FIDSDataServices | B2EA | src/main/resources/sql/arrival.sql |
| FIDSDataServices | BAE1 | src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql |
| FIDSDataServices | BAE2 | src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql |
| FIDSDataServices | BAS1 | src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql |
| FIDSDataServices | BAS2 | src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql |
| FIDSDataServices | BLT1 | src/main/resources/sql/belt.sql |
| FIDSDataServices | BLT2 | src/main/resources/sql/belt.sql |
| FIDSDataServices | DES3 | src/main/resources/sql/counter-dedicated.sql, src/main/resources/sql/departure.sql, src/main/resources/sql/gate.sql |
| FIDSDataServices | DES4 | src/main/resources/sql/counter-dedicated.sql, src/main/resources/sql/departure.sql, src/main/resources/sql/gate.sql, src/main/resources/sql/staff.sql |
| FIDSDataServices | DIVR | src/main/resources/sql/staff.sql |
| FIDSDataServices | EIBT | src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql |
| FIDSDataServices | EOBT | src/main/resources/sql/counter-dedicated.sql, src/main/resources/sql/departure.sql, src/main/resources/sql/gate-display-change-history.sql, src/main/resources/sql/gate.sql |
| FIDSDataServices | ETOA | src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql |
| FIDSDataServices | ETOD | src/main/resources/sql/counter-dedicated.sql, src/main/resources/sql/departure.sql, src/main/resources/sql/gate.sql |
| FIDSDataServices | FLNO | src/main/resources/sql/arrival-divert-recovery-batch.sql, src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql, src/main/resources/sql/counter-dedicated.sql, src/main/resources/sql/departure.sql, src/main/resources/sql/gate.sql |
| FIDSDataServices | FTYP | src/main/resources/sql/arrival-divert-recovery-batch.sql, src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql, src/main/resources/sql/counter-dedicated.sql, src/main/resources/sql/departure.sql, src/main/resources/sql/gate-display-change-history.sql, src/main/resources/sql/gate.sql |
| FIDSDataServices | GD1Y | src/main/resources/sql/departure.sql, src/main/resources/sql/gate.sql |
| FIDSDataServices | GD2Y | src/main/resources/sql/departure.sql, src/main/resources/sql/gate.sql |
| FIDSDataServices | GTA1 | src/main/resources/sql/belt.sql |
| FIDSDataServices | GTA2 | src/main/resources/sql/belt.sql |
| FIDSDataServices | GTD1 | src/main/resources/sql/counter-dedicated.sql, src/main/resources/sql/departure.sql, src/main/resources/sql/gate.sql |
| FIDSDataServices | GTD2 | src/main/resources/sql/counter-dedicated.sql, src/main/resources/sql/departure.sql, src/main/resources/sql/gate.sql |
| FIDSDataServices | HOPO | src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql, src/main/resources/sql/counter-codeshare-batch.sql, src/main/resources/sql/counter-dedicated.sql, src/main/resources/sql/departure.sql, src/main/resources/sql/gate-change-times.sql, src/main/resources/sql/gate.sql, src/main/resources/sql/staff.sql |
| FIDSDataServices | JFNO | src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql, src/main/resources/sql/counter-codeshare-batch.sql, src/main/resources/sql/counter-dedicated.sql, src/main/resources/sql/departure.sql, src/main/resources/sql/gate.sql |
| FIDSDataServices | LAND | src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql |
| FIDSDataServices | ORG3 | src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql |
| FIDSDataServices | ORG4 | src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql, src/main/resources/sql/staff.sql |
| FIDSDataServices | PSTA | src/main/resources/sql/staff.sql |
| FIDSDataServices | PSTD | src/main/resources/sql/gate.sql, src/main/resources/sql/staff.sql |
| FIDSDataServices | REGN | src/main/resources/sql/staff.sql |
| FIDSDataServices | REM2 | src/main/resources/sql/departure.sql |
| FIDSDataServices | REMP | src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql, src/main/resources/sql/counter-dedicated.sql, src/main/resources/sql/departure.sql, src/main/resources/sql/gate.sql, src/main/resources/sql/staff.sql |
| FIDSDataServices | SIBT | src/main/resources/sql/arrival-divert-recovery-batch.sql, src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql |
| FIDSDataServices | SOBT | src/main/resources/sql/counter-codeshare-batch.sql, src/main/resources/sql/counter-dedicated.sql, src/main/resources/sql/departure.sql, src/main/resources/sql/gate-display-change-history.sql, src/main/resources/sql/gate.sql |
| FIDSDataServices | STEV | src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql, src/main/resources/sql/counter-dedicated.sql, src/main/resources/sql/departure.sql, src/main/resources/sql/gate-display-change-history.sql, src/main/resources/sql/gate.sql |
| FIDSDataServices | TTYP | src/main/resources/sql/arrival.sql, src/main/resources/sql/departure.sql, src/main/resources/sql/gate-display-change-history.sql, src/main/resources/sql/gate.sql |
| FIDSDataServices | URNO | src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql, src/main/resources/sql/counter-dedicated.sql, src/main/resources/sql/departure.sql, src/main/resources/sql/gate-change-times.sql, src/main/resources/sql/gate-display-change-history.sql, src/main/resources/sql/gate.sql, src/main/resources/sql/staff.sql |
| FIDSDataServices | VIAL | src/main/resources/sql/arrival.sql, src/main/resources/sql/belt.sql, src/main/resources/sql/counter-dedicated.sql, src/main/resources/sql/departure.sql, src/main/resources/sql/gate.sql, src/main/resources/sql/staff.sql |
| xmids_backend | ADID | src/main/java/com/sfis/xmids/repository/FlightRepository.java, src/main/java/com/sfis/xmids/service/IFIMSConnectService.java |
| xmids_backend | AIBT | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| xmids_backend | ALC2 | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| xmids_backend | ASBT | src/main/java/com/sfis/xmids/service/GateService.java |
| xmids_backend | ATOT | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| xmids_backend | BAE1 | src/main/java/com/sfis/xmids/repository/FlightRepository.java, src/main/java/com/sfis/xmids/service/BeltService.java |
| xmids_backend | BAE2 | src/main/java/com/sfis/xmids/repository/FlightRepository.java, src/main/java/com/sfis/xmids/service/BeltService.java |
| xmids_backend | BAS1 | src/main/java/com/sfis/xmids/repository/FlightRepository.java, src/main/java/com/sfis/xmids/service/BeltService.java |
| xmids_backend | BAS2 | src/main/java/com/sfis/xmids/repository/FlightRepository.java, src/main/java/com/sfis/xmids/service/BeltService.java |
| xmids_backend | BLT1 | src/main/java/com/sfis/xmids/repository/FlightRepository.java, src/main/java/com/sfis/xmids/service/IFIMSConnectService.java |
| xmids_backend | BLT2 | src/main/java/com/sfis/xmids/repository/FlightRepository.java, src/main/java/com/sfis/xmids/service/IFIMSConnectService.java |
| xmids_backend | BOAO | src/main/java/com/sfis/xmids/service/GateService.java |
| xmids_backend | CSGN | src/main/java/com/sfis/xmids/service/IFIMSConnectService.java |
| xmids_backend | DES4 | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| xmids_backend | EOBT | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| xmids_backend | ETOA | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| xmids_backend | ETOD | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| xmids_backend | FCAL | src/main/java/com/sfis/xmids/service/GateService.java |
| xmids_backend | FLNO | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| xmids_backend | FTYP | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| xmids_backend | GD1X | src/main/java/com/sfis/xmids/repository/FlightRepository.java, src/main/java/com/sfis/xmids/service/GateService.java |
| xmids_backend | GD1Y | src/main/java/com/sfis/xmids/repository/FlightRepository.java, src/main/java/com/sfis/xmids/service/GateService.java |
| xmids_backend | GD2X | src/main/java/com/sfis/xmids/repository/FlightRepository.java, src/main/java/com/sfis/xmids/service/GateService.java |
| xmids_backend | GD2Y | src/main/java/com/sfis/xmids/repository/FlightRepository.java, src/main/java/com/sfis/xmids/service/GateService.java |
| xmids_backend | GTD1 | src/main/java/com/sfis/xmids/repository/FlightRepository.java, src/main/java/com/sfis/xmids/service/IFIMSConnectService.java |
| xmids_backend | GTD2 | src/main/java/com/sfis/xmids/repository/FlightRepository.java, src/main/java/com/sfis/xmids/service/IFIMSConnectService.java |
| xmids_backend | HOPO | src/main/java/com/sfis/xmids/repository/FlightRepository.java, src/main/java/com/sfis/xmids/service/IFIMSConnectService.java |
| xmids_backend | JFNO | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| xmids_backend | LAND | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| xmids_backend | ORG3 | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| xmids_backend | ORG4 | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| xmids_backend | REMP | src/main/java/com/sfis/xmids/repository/FlightRepository.java, src/main/java/com/sfis/xmids/service/GateService.java |
| xmids_backend | SIBT | src/main/java/com/sfis/xmids/service/IFIMSConnectService.java |
| xmids_backend | SOBT | src/main/java/com/sfis/xmids/repository/FlightRepository.java, src/main/java/com/sfis/xmids/service/IFIMSConnectService.java |
| xmids_backend | STOA | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| xmids_backend | STOD | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| xmids_backend | TIFA | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| xmids_backend | TOBT | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| xmids_backend | TSAT | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| xmids_backend | TTYP | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| xmids_backend | URNO | src/main/java/com/sfis/xmids/repository/FlightRepository.java, src/main/java/com/sfis/xmids/service/IFIMSConnectService.java |
| xmids_backend | VIAL | src/main/java/com/sfis/xmids/repository/FlightRepository.java |
| isscore-backend | ACT5 | src/main/java/sf/sfis/isscore/service/FlightPermitService.java, src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | ADID | src/main/java/sf/sfis/isscore/service/DocumentService.java, src/main/java/sf/sfis/isscore/service/FlightPermitService.java, src/main/java/sf/sfis/isscore/service/FlightService.java, src/main/java/sf/sfis/isscore/service/ServiceService.java |
| isscore-backend | ALC2 | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | ALC3 | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | BLT1 | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | BLT2 | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | DES3 | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | EIBT | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | EOBT | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | EXT1 | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | FLNO | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | FLTI | src/main/java/sf/sfis/isscore/service/DocumentService.java, src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | FTYP | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | GTA1 | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | GTA2 | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | GTD1 | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | GTD2 | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | HOPO | src/main/java/sf/sfis/isscore/service/DocumentService.java, src/main/java/sf/sfis/isscore/service/FlightPermitService.java, src/main/java/sf/sfis/isscore/service/FlightService.java, src/main/java/sf/sfis/isscore/service/ServiceService.java |
| isscore-backend | JCNT | src/main/java/sf/sfis/isscore/service/FlightPermitService.java |
| isscore-backend | JFNO | src/main/java/sf/sfis/isscore/service/FlightPermitService.java, src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | MTOW | src/main/java/sf/sfis/isscore/service/FlightPermitService.java, src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | ORG3 | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | PSTA | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | PSTD | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | REGN | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | REM1 | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | RKEY | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | ROUTE | src/main/java/sf/sfis/isscore/service/FlightPermitService.java |
| isscore-backend | SIBT | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | SOBT | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | TTYP | src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | URNO | src/main/java/sf/sfis/isscore/service/FlightPermitService.java, src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | VIA3 | src/main/java/sf/sfis/isscore/service/FlightPermitService.java, src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | VIA4 | src/main/java/sf/sfis/isscore/service/FlightPermitService.java |
| isscore-backend | VIAL | src/main/java/sf/sfis/isscore/service/FlightPermitService.java, src/main/java/sf/sfis/isscore/service/FlightService.java |
| isscore-backend | VIAN | src/main/java/sf/sfis/isscore/service/FlightPermitService.java |
| ISSReport-backend | ACGT | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | ACT5 | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | ADID | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | AIBT | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | ALC3 | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | ALDT | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | AOBT | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | ARDT | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | ASBT | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | ATOT | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | CSGN | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | CTOT | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | DES3 | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | EIBT | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | EOBT | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | FLNO | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | FLTI | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | FTYP | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | HOPO | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | ORG3 | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | PSTA | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | PSTD | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | REGN | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | RKEY | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | SIBT | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | SOBT | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | TIFD | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | TOBT | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | TSAT | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | TTYP | src/main/java/com/iss/issreport/Repository/FosRepository.java |
| ISSReport-backend | URNO | src/main/java/com/iss/issreport/Repository/FosRepository.java |

## Files containing SELECT * and a table reference

- ISSReport-backend/src/main/java/com/iss/issreport/Repository/FosRepository.java

