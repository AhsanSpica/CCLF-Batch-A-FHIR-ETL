package com.example.mdbspringboot;

import org.hl7.fhir.r4.model.ExplanationOfBenefit;
import org.hl7.fhir.r4.model.Type;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.*;

class BatchFhirResources {
    @Test
    void eobPost()
    {
        int eobcount=1;
        String sqlEob = "select distinct c1.cur_clm_uniq_id , c1.clm_adjsmt_type_cd as eob_status,";
        sqlEob+= "c1.cur_clm_uniq_id as eob_Identifier, c1.clm_oprtnl_dsprprtnt_amt extension_valueMoney_value1, ";
        sqlEob+= "	c1.clm_oprtnl_ime_amt as extension_valueMoney_value2,c1.clm_hipps_uncompd_care_amt as extension_valueMoney_value3,";
        sqlEob+= "	c1.clm_type_cd c1clm_type_cd,";
        sqlEob+= "	c1.clm_from_dt as billablePeriod_start, c1.clm_thru_dt as billablePeriod_end,";
        sqlEob+= "	c1.clm_bill_fac_type_cd c1billfactp,c1.clm_bill_clsfctn_cd c1billfac,";

        sqlEob+= "(c1.prncpl_dgns_cd) as prncpl_dgns_cd, (c1.admtg_dgns_cd) as admtg_dgns_cd,";
        sqlEob+= "c1.admtg_dgns_cd,c1.clm_mdcr_npmt_rsn_cd extarraycode,";
        sqlEob+= "		COALESCE(c1.clm_pmt_amt,'0') as Eob_payment_amount_value,";
        sqlEob+= "c1.clm_nch_prmry_pyr_cd clm_nch_prmry_pyr_cd_sicc,c1.prvdr_fac_fips_st_cd prvdr_fac_fips_st_cd,";
        sqlEob+= "		c1.bene_ptnt_stus_cd, c1.dgns_drg_cd diagrgrscccode,";
        sqlEob+= "		c1.clm_op_srvc_type_cd clm_op_srvc_type_cd, c1.fac_prvdr_npi_num as Eob_contained_identifier_value,";
        sqlEob+= "c1.oprtg_prvdr_npi_num as Eob_careTeam_provider_npi_op,";
        sqlEob+= "	c1.atndg_prvdr_npi_num as Eob_careTeam_provider_npi_atndg,";
        sqlEob+= "c1.othr_prvdr_npi_num as Eob_careTeam_provider_npi_oth,";
        sqlEob+= "	c1.clm_adjsmt_type_cd ,clm_efctv_dt as Eob_supportingInfo_timingDate,";
        sqlEob+= "c1.clm_admsn_type_cd as  siccc_admsn_type,";
        sqlEob+= "	c1.clm_admsn_src_cd as siccc_admsn_src,";
        sqlEob+= "c1.clm_bill_freq_cd as Eob_billablePeriod_extension_valueCoding_code1,";
        sqlEob+= "	c1.clm_query_cd as Eob_billablePeriod_extension_valueCoding_code2,";
        sqlEob+= "c1.dgns_prcdr_icd_ind as diagnosis_code2,";
        sqlEob+= "	COALESCE(c1.clm_mdcr_instnl_tot_chrg_amt,'0.0') as total_amount_value,";
        sqlEob+= "c1.clm_mdcr_ip_pps_cptl_ime_amt as benefitBalance_financial_usedMoney_value1,";

        sqlEob+= "c1.clm_mdcr_ip_pps_dsprprtnt_amt	as benefitBalance_financial_usedMoney_value2";
        sqlEob+= "	";
        //sqlEob+= "from c_c_l_f1_s c1";


        String sqlEob2 =" ";
        //	sqlEob2	+= 	"select distinct ";
        sqlEob2	+= 	", ";
        sqlEob2	+= 	"c2.cclf_identifier,c2.cur_clm_uniq_id, c2.bene_mbi_id,c2.clm_type_cd  as c2clm_type_cd,";
        sqlEob2	+= 	"c2.clm_line_from_dt as Eob_item_servicedPeriod_start,";
        sqlEob2	+= 	"c2.clm_line_thru_dt as Eob_item_servicedPeriod_end ,c2.clm_line_prod_rev_ctr_cd as Eob_item_revenue_coding_code,";
        sqlEob2	+= 	"c2.clm_line_instnl_rev_ctr_dt Eob_item_servicedDate,c2.clm_line_hcpcs_cd as Eob_item_productOrService_coding_code,";
        sqlEob2	+= "c2.prvdr_oscar_num EOB_ident,	c2.clm_from_dt as Eob_billablePeriod_start,c2.clm_thru_dt as Eob_billablePeriod_end,";
        sqlEob2	+= "c2.clm_line_srvc_unit_qty as Eob_item_quantity_value,";
        sqlEob2	+= 	"c2.clm_line_cvrd_pd_amt as Eob_item_adjudication_amount_value,";
        sqlEob2	+= "c2.hcpcs_1_mdfr_cd as Eob_item_modifier_coding_code1,";
        sqlEob2	+= " c2.hcpcs_2_mdfr_cd as Eob_item_modifier_coding_code2,";
        sqlEob2	+= "c2.hcpcs_3_mdfr_cd as Eob_item_modifier_coding_code3,";
        sqlEob2	+= 	"c2.hcpcs_4_mdfr_cd as Eob_item_modifier_coding_code4, 	c2.hcpcs_5_mdfr_cd as Eob_item_modifier_coding_code5,";
        sqlEob2	+= 	"c2.clm_rev_apc_hipps_cd as Eob_item_revenue_coding_code" ;


        String sqlEob3 = ",COALESCE(c3.clm_type_cd,'') c3clm_type_cd,COALESCE(c3.clm_val_sqnc_num,'0') as c3sqnc_num,";
        sqlEob3 += "COALESCE(c3.clm_prcdr_cd,'') c3clm_prcdr_cd, COALESCE(c3.clm_prcdr_prfrm_dt,'0000-00-00') as c3procprmdt," +
                "COALESCE(c3.prvdr_oscar_num,'') c3prvdr_oscar_num,";
        sqlEob3 += "c3.clm_from_dt,c3.clm_thru_dt,	COALESCE(c3.dgns_prcdr_icd_ind,'') as diagnosis_code3,";

        sqlEob3 += "COALESCE(c4.clm_type_cd,'') as c4clm_type_cd,COALESCE(c4.clm_prod_type_cd,'') as c4prod_type,";
        sqlEob3 += "COALESCE(c4.clm_val_sqnc_num,'0') as c4sqnc_num,COALESCE(c4.clm_dgns_cd,'') as c4dgnscd,";
        sqlEob3 += "c4.prvdr_oscar_num,c4.clm_from_dt,c4.clm_thru_dt,COALESCE(c4.clm_poa_ind,'') as c4diagext	,";
        sqlEob3 += "COALESCE(c4.dgns_prcdr_icd_ind,'') as diagnosis_code4 ";

       String sql = sqlEob + sqlEob2 + sqlEob3 + " from c_c_l_f1_s c1 left join c_c_l_f2_s c2 on ";
        sql += "c1.bene_mbi_id=c2.bene_mbi_id and  c1.cur_clm_uniq_id=c2.cur_clm_uniq_id ";
        sql += " left join c_c_l_f3_s c3 on";
        sql += "  c1.bene_mbi_id=c3.bene_mbi_id and  c1.cur_clm_uniq_id=c3.cur_clm_uniq_id ";
        sql += "  left join c_c_l_f4_s c4  on";
        sql += " c1.bene_mbi_id=c4.bene_mbi_id and  c1.cur_clm_uniq_id=c4.cur_clm_uniq_id ";
        sql += " where ";
        sql += " c1.bene_mbi_id ='1AF2YV6TT17' and c1.cur_clm_uniq_id  ='0097592635110' and";
        sql += " c1.atndg_prvdr_npi_num  ='1740623818'  ";
        try {
        Class.forName("org.postgresql.Driver");
        Connection conn = DriverManager.getConnection(
                "jdbc:postgresql://3.236.102.222:5432/cclfdb",
                "postgres", "Dataqhealth1");

        Statement stmt7 = conn.createStatement();
        ResultSet rseteob = stmt7.executeQuery(sql);
        ExplanationOfBenefit eob = new ExplanationOfBenefit();

        List<ExplanationOfBenefit.DiagnosisComponent> ldc = new ArrayList<>();
        List<ExplanationOfBenefit.ProcedureComponent> pcL = new ArrayList <ExplanationOfBenefit.ProcedureComponent>();
        List<ExplanationOfBenefit.ItemComponent> ItemsL = new ArrayList<ExplanationOfBenefit.ItemComponent>();
        ExplanationOfBenefit.SupportingInformationComponent sic = new ExplanationOfBenefit.SupportingInformationComponent();
        ExplanationOfBenefit.InsuranceComponent insurC= new ExplanationOfBenefit.InsuranceComponent();
        ExplanationOfBenefit.TotalComponent totAmtCmp = new ExplanationOfBenefit.TotalComponent();
        org.hl7.fhir.r4.model.CodeableConcept etcco = new org.hl7.fhir.r4.model.CodeableConcept();


            while (rseteob.next()) {
                try {   //within while iteration

                    List<ExplanationOfBenefit.CareTeamComponent> ctclist = new ArrayList<ExplanationOfBenefit.CareTeamComponent>();
                    List<org.hl7.fhir.r4.model.Extension> billextL = new ArrayList<org.hl7.fhir.r4.model.Extension>();
                    List<org.hl7.fhir.r4.model.Coding> sicl = new ArrayList<org.hl7.fhir.r4.model.Coding>();
                    List<org.hl7.fhir.r4.model.Coding> eobtpl = new ArrayList<org.hl7.fhir.r4.model.Coding>();
                    List<ExplanationOfBenefit.BenefitBalanceComponent> bbL = new ArrayList<ExplanationOfBenefit.BenefitBalanceComponent>();
                    List<org.hl7.fhir.r4.model.Coding> modlist = new ArrayList<org.hl7.fhir.r4.model.Coding>();
                    List<org.hl7.fhir.r4.model.Extension> eobextl = new ArrayList<org.hl7.fhir.r4.model.Extension>();

                    eobcount++;
                    org.hl7.fhir.r4.model.Reference patientReference2 = new org.hl7.fhir.r4.model.Reference();
                    org.hl7.fhir.r4.model.Reference providerreference2 = new org.hl7.fhir.r4.model.Reference();
                    String eobisps = "";
                    String eobispe = "";
                    String eobisd = "";

                    eobisps = rseteob.getString("Eob_item_servicedPeriod_start");
                    eobispe = rseteob.getString("Eob_item_servicedPeriod_end");
                    String eobircc = rseteob.getString("Eob_item_revenue_coding_code");
                    eobisd = rseteob.getString("Eob_item_servicedDate");
                    String eobipscc = rseteob.getString("Eob_item_productorService_coding_code");
                    String eobimcc1 = rseteob.getString("Eob_item_modifier_coding_code1");
                    String	eobimcc2 = rseteob.getString("Eob_item_modifier_coding_code2");
                    String eobimcc3 = rseteob.getString("Eob_item_modifier_coding_code3");
                    String	eobiqv = rseteob.getString("Eob_item_quantity_value");
                    String eobiaav = rseteob.getString("Eob_item_adjudication_amount_value");
                    String atndnpi = rseteob.getString("Eob_careTeam_provider_npi_atndg");
                    String opdnpi = rseteob.getString("Eob_careTeam_provider_npi_op");
                    String othdnpi = rseteob.getString("Eob_careTeam_provider_npi_oth");
                    String billstdate = rseteob.getString("billablePeriod_start").trim();
                    String billeddate = rseteob.getString("billablePeriod_end").trim();
                    String eobbbUM1 = rseteob.getString("benefitBalance_financial_usedMoney_value1").trim();
                    String eobbbUM2 = rseteob.getString("benefitBalance_financial_usedMoney_value2").trim();

                    //amendment after review 15th mrch
                    String eobSItiming = rseteob.getString("Eob_supportingInfo_timingDate").trim();//sqlEob+= "Eob_supportingInfo_timingDate";
                    String eobSIcode1 = rseteob.getString("clm_nch_prmry_pyr_cd_sicc").trim(); //Eob.supportingInfo[N].code.coding.cod
                    String eobSIcode2 = rseteob.getString("siccc_admsn_type").trim();//CLM_ADMSN_TYPE_CD	sqlEob+= "Eob_supportingInfo_code_coding_code";
                    String eobSIcode3 = rseteob.getString("siccc_admsn_src").trim();//CLM_ADMSN_SRC_CD	sqlEob+= "supportingInfo_code_coding_code";
                    String eobSIcode4 = rseteob.getString("diagrgrscccode").trim();//DGNS_DRG_CD	sqlEob+= "supportingInfo_code_coding_code";

                    String prfac = rseteob.getString("prvdr_fac_fips_st_cd").trim(); //no method found
                    String c1billfactp = rseteob.getString("c1billfactp").trim();
                    String c1ext2 = rseteob.getString("extarraycode").trim();
                    String eobextvm1 = rseteob.getString("extension_valueMoney_value1").trim(); //no method found
                    String eobextvm2 = rseteob.getString("extension_valueMoney_value2").trim();//no method found
                    String eobextvm3 = rseteob.getString("extension_valueMoney_value3").trim();//no method found
                    String billextvc = rseteob.getString("Eob_billablePeriod_extension_valueCoding_code1").trim();//added
                    String billextvc2 = rseteob.getString("Eob_billablePeriod_extension_valueCoding_code2").trim();//added CLM_QUERY_CD
                    String Eobtpcd1 = rseteob.getString("clm_op_srvc_type_cd").trim();// Eob.type.coding[N].code
                    String EobctIdent = rseteob.getString("Eob_contained_identifier_value").trim();//FAC_PRVDR_NPI_NUM //Eob_contained_identifier_value

                    String procdt = rseteob.getString("c3procprmdt").trim();
                    String dproccd = rseteob.getString("c4prod_type");
                    String ddcc1 = rseteob.getString("c4dgnscd"); //ccclf4.clm_dgns_cd//Eob.diagnosis[N].diagnosisCodeableConcept.coding[X].code
                    String Eobtpcd2 = rseteob.getString("c1clm_type_cd"); //Eob.type.coding[N].code
                    String c1prnpdiag = rseteob.getString("prncpl_dgns_cd");
                    String c1admtdiag = rseteob.getString("admtg_dgns_cd");
                    String c2diag = rseteob.getString("diagnosis_code2");//c1.dgns_prcdr_icd_ind no method found
                    String c3diag = rseteob.getString("diagnosis_code3");//c2.dgns_prcdr_icd_ind no method found
                    String c4diag = rseteob.getString("diagnosis_code4");//c3.dgns_prcdr_icd_ind no method found
                    String dextcc = rseteob.getString("c4diagext");
                    String c1billfac = rseteob.getString("c1billfac");
                    String c3clm_prcdr_cd = rseteob.getString("c3clm_prcdr_cd");

                    Date billsdate = new SimpleDateFormat("yyyy-mm-dd").parse(billstdate);
                    Date billedate = new SimpleDateFormat("yyyy-mm-dd").parse(billeddate);
                    Date prcdrdt = new SimpleDateFormat("yyyy-mm-dd").parse(procdt);
                    String clmpseqnum = rseteob.getString("c3sqnc_num");
                    String clmdseqnum = rseteob.getString("c4sqnc_num");// for 	c4.clm_dgns_cd
                    Long longmoney = (long) Double.parseDouble(rseteob.getString("total_amount_value").trim());
                    Long paymoney = (long) Double.parseDouble(rseteob.getString("Eob_payment_amount_value").trim());

                    org.hl7.fhir.r4.model.CodeableConcept pscode = new org.hl7.fhir.r4.model.CodeableConcept();
                    org.hl7.fhir.r4.model.CodeableConcept revcode = new org.hl7.fhir.r4.model.CodeableConcept();
                    org.hl7.fhir.r4.model.CodeableConcept modcode = new org.hl7.fhir.r4.model.CodeableConcept();
                    org.hl7.fhir.r4.model.Coding modcoding = new org.hl7.fhir.r4.model.Coding();
                    org.hl7.fhir.r4.model.Coding pscoding = new org.hl7.fhir.r4.model.Coding();
                    org.hl7.fhir.r4.model.Coding etcoding = new org.hl7.fhir.r4.model.Coding();
                    org.hl7.fhir.r4.model.CodeableConcept prccd = new org.hl7.fhir.r4.model.CodeableConcept();
                    org.hl7.fhir.r4.model.Coding coding = new org.hl7.fhir.r4.model.Coding();
                    ExplanationOfBenefit.CareTeamComponent ctc = new ExplanationOfBenefit.CareTeamComponent();
                    ExplanationOfBenefit.CareTeamComponent ctc2 = new ExplanationOfBenefit.CareTeamComponent();
                    ExplanationOfBenefit.CareTeamComponent ctc3 = new ExplanationOfBenefit.CareTeamComponent();

                    pscoding.setCode(eobipscc);
                    pscode.addCoding(pscoding);
                    org.hl7.fhir.r4.model.Coding revcoding = new org.hl7.fhir.r4.model.Coding();
                    revcoding.setCode(eobircc);
                    revcode.addCoding(revcoding);
                    //revcode.addCoding
                    org.hl7.fhir.r4.model.Money adjudimoney = new org.hl7.fhir.r4.model.Money();
                    Double eobiaavD = Double.parseDouble(eobiaav);
                    adjudimoney.setValue(eobiaavD);
                    ExplanationOfBenefit.ItemComponent item = new ExplanationOfBenefit.ItemComponent();
                    ExplanationOfBenefit.AdjudicationComponent adjudi = new ExplanationOfBenefit.AdjudicationComponent();
                    adjudi.setAmount(adjudimoney);
                    item.addAdjudication(adjudi);
                    Type itemloc = new org.hl7.fhir.r4.model.Address();
                    //itemloc
                    //	item.set
                    //	Eob_billablePeriod_extension_valueCoding_code

                    //add contained
                    //	org.hl7.fhir.r4.model.Resource eobconres=

                    //eob.addContained(EobctIdent);

                    org.hl7.fhir.r4.model.Quantity itemquantity = new org.hl7.fhir.r4.model.Quantity();
                    itemquantity.setValue(Double.parseDouble(eobiqv));

                    modcoding.setCode(eobimcc1);
                    modlist.add(modcoding);
                    modcoding.setCode(eobimcc2);
                    modlist.add(modcoding);
                    modcoding.setCode(eobimcc3);
                    modlist.add(modcoding);
                    modcode.setCoding(modlist);
                    item.addModifier(modcode);
                    item.setQuantity(itemquantity);
                    item.setRevenue(revcode);
                    item.setProductOrService(pscode);
                    org.hl7.fhir.r4.model.Reference pracreference2 = new org.hl7.fhir.r4.model.Reference();

                    org.hl7.fhir.r4.model.Reference claimRef = new org.hl7.fhir.r4.model.Reference();
                    ExplanationOfBenefit.DiagnosisComponent diagnosis = new ExplanationOfBenefit.DiagnosisComponent();
                    org.hl7.fhir.r4.model.Extension c4exd = new org.hl7.fhir.r4.model.Extension();

                    //c3clm_prcdr_cd
                    //clmpseqnum
                    ExplanationOfBenefit.ProcedureComponent eobprcc = new ExplanationOfBenefit.ProcedureComponent();
                    org.hl7.fhir.r4.model.CodeableConcept eobprccd = new org.hl7.fhir.r4.model.CodeableConcept();
                    org.hl7.fhir.r4.model.Coding prccoding = new org.hl7.fhir.r4.model.Coding();
                    prccoding.setCode(c3clm_prcdr_cd);
                    eobprccd.setCoding(Arrays.asList(prccoding));
                    eobprcc.setSequence(Integer.parseInt(clmpseqnum));
                    eobprcc.addType(eobprccd);
                    eob.addProcedure(eobprcc);
                    ExplanationOfBenefit.BenefitBalanceComponent bbc = new ExplanationOfBenefit.BenefitBalanceComponent();
                    ExplanationOfBenefit.BenefitComponent bc = new ExplanationOfBenefit.BenefitComponent();

                    Type bbum = new org.hl7.fhir.r4.model.Money();
                    bbum.setId(eobbbUM1);
                    bc.setUsed(bbum);
                    bbc.addFinancial(bc);
                    bbL.add(bbc);

                    bbum.setId(eobbbUM2);
                    bc.setUsed(bbum);
                    bbc.addFinancial(bc);
                    bbL.add(bbc);
                    eob.setBenefitBalance(bbL);
                    //eobbbUM1
                    //eob.addExtension()
                    org.hl7.fhir.r4.model.Extension eobext = new org.hl7.fhir.r4.model.Extension();
                    Type eobexttp1 = new org.hl7.fhir.r4.model.CodeableConcept();
                    Type eobexttp2 = new org.hl7.fhir.r4.model.CodeableConcept();

                    org.hl7.fhir.r4.model.Reference eobfacref = new org.hl7.fhir.r4.model.Reference();
                    org.hl7.fhir.r4.model.Extension eobfacext = new org.hl7.fhir.r4.model.Extension();
                    Type eobfacexttpcd = new org.hl7.fhir.r4.model.CodeableConcept();
                    eobfacexttpcd.setId(c1billfactp);
                    eobfacext.setValue(eobfacexttpcd);

                    eobfacref.addExtension(eobfacext);
                    eob.setFacility(eobfacref);
                    //c1billfac
                    //c1ext2
                    //

                    eobexttp1.setId(c1billfac);
                    eobexttp2.setId(c1ext2);
                    eobext.setValue(eobexttp1);
                    //eobext.value no place found for setting valuemoney
                    eobextl.add(eobext);
                    eobext.setValue(eobexttp2);
                    eobextl.add(eobext);
                    eob.setExtension(eobextl);
                    etcoding.setCode(Eobtpcd1);
                    eobtpl.add(etcoding);
                    etcoding.setCode(Eobtpcd2);
                    eobtpl.add(etcoding);
                    etcco.setCoding(eobtpl);
                    pracreference2.setDisplay("MARK BARNETT JOHNSON");
                    pracreference2.setReference("Practitioner/" + "235262");
                    ctc.setId(atndnpi);
                    ctc.setProvider(pracreference2);
                    ctclist.add(ctc);
                    ctc2.setId(opdnpi);
                    ctclist.add(ctc2);
                    ctc3.setId(othdnpi);
                    ctclist.add(ctc3);
                    //ExplanationOfBenefit.BenefitComponent bcomp = new ExplanationOfBenefit.BenefitComponent();
                    //usedbbmoney.castToMoney()
                    //bcomp.setUsed()
                    //bbc.addFinancial()

                    Type dccode = new org.hl7.fhir.r4.model.CodeableConcept();
                    dccode.setId(ddcc1.trim());////clm_dgns_cd
                    diagnosis.setDiagnosis(dccode);
                    diagnosis.setSequence(Integer.parseInt(clmdseqnum));//c4sqnc_num

                    Type extpcode = new org.hl7.fhir.r4.model.CodeableConcept();
                    extpcode.setId(dextcc); //c4diagext Eob.diagnosis[N].type.coding.code
                    coding.setCode(dproccd);//c4prod_type Eob.diagnosis[N].type.coding.code
                    prccd.addCoding(coding);//c4prod_type Eob.diagnosis[N].type.coding.code
                    diagnosis.addType(prccd);//c4prod_type Eob.diagnosis[N].type.coding.code
                    c4exd.setValue(extpcode);
                    diagnosis.addExtension(c4exd);
                    ldc.add(diagnosis);
                    ExplanationOfBenefit.DiagnosisComponent prdiagnosis = new ExplanationOfBenefit.DiagnosisComponent();
                    ExplanationOfBenefit.DiagnosisComponent addiagnosis = new ExplanationOfBenefit.DiagnosisComponent();
                    Type prcode1 = new org.hl7.fhir.r4.model.CodeableConcept();
                    Type adcode1 = new org.hl7.fhir.r4.model.CodeableConcept();
                    Type dccode2 = new org.hl7.fhir.r4.model.CodeableConcept();
                    Type dccode3 = new org.hl7.fhir.r4.model.CodeableConcept();
                    Type dccode4 = new org.hl7.fhir.r4.model.CodeableConcept();
                    org.hl7.fhir.r4.model.CodeableConcept diagtype = new org.hl7.fhir.r4.model.CodeableConcept();

                    prcode1.setId(c1prnpdiag.trim());
                    prdiagnosis.setDiagnosis(prcode1);
                    ldc.add(prdiagnosis);
                    adcode1.setId(c1admtdiag.trim());
                    addiagnosis.setDiagnosis(adcode1);
                    ldc.add(addiagnosis);
                    ExplanationOfBenefit.DiagnosisComponent diagnosis2 = new ExplanationOfBenefit.DiagnosisComponent();
                    //	dccode2.setId(c2diag.trim());//c1.dgns_prcdr_icd_ind

                    //diagnosis2.setDiagnosis(dccode2);

                    //ldc.add(diagnosis2);
                    ExplanationOfBenefit.DiagnosisComponent diagnosis3 = new ExplanationOfBenefit.DiagnosisComponent();

                    //	dccode3.setId(c3diag.trim());
                    //diagnosis3.setDiagnosis(dccode3);//c3.dgns_prcdr_icd_ind
                    //ldc.add(diagnosis3);
                    ExplanationOfBenefit.DiagnosisComponent diagnosis4 = new ExplanationOfBenefit.DiagnosisComponent();
                    dccode4.setId(c4diag.trim());

                    diagnosis4.setDiagnosis(dccode4);//c4.dgns_prcdr_icd_ind
                    //ldc.add(diagnosis4);
                    eob.setDiagnosis(ldc);

                    //diagnosis.setType();
                    //diagnosis.setOnAdmission();
                    //diagnosis.setPackageCode();
                    //eob.addBenefitBalance(bbc);
                    org.hl7.fhir.r4.model.Period billper = new org.hl7.fhir.r4.model.Period();
                    billper.setStart(billsdate);
                    billper.setEnd(billedate);
                    org.hl7.fhir.r4.model.Extension billext = new org.hl7.fhir.r4.model.Extension();

                    Type billvc = new org.hl7.fhir.r4.model.CodeableConcept();

                    //Eob_billablePeriod_extension_valueCoding_code2
                    //		Eob_billablePeriod_extension_valueCoding_code2
                    org.hl7.fhir.r4.model.CodeableConcept siccc = new org.hl7.fhir.r4.model.CodeableConcept();
                    org.hl7.fhir.r4.model.Coding sicoding = new org.hl7.fhir.r4.model.Coding();
                    org.hl7.fhir.r4.model.Coding sicoding2 = new org.hl7.fhir.r4.model.Coding();
                    org.hl7.fhir.r4.model.Coding sicoding3 = new org.hl7.fhir.r4.model.Coding();
                    org.hl7.fhir.r4.model.Coding sicoding4 = new org.hl7.fhir.r4.model.Coding();

                    sicoding.setCode(eobSIcode1);
                    sicoding.setDisplay("Primary_Payer");
                    sicl.add(sicoding);
                    sicoding2.setCode(eobSIcode2);
                    sicoding2.setDisplay("Admission_Type");
                    sicl.add(sicoding2);
                    sicoding3.setCode(eobSIcode3);
                    sicoding3.setDisplay("Admission_Source");
                    sicl.add(sicoding3);
                    sicoding4.setCode(eobSIcode4);
                    sicoding4.setDisplay("Diagnosis_Related_Group_Code");
                    sicl.add(sicoding4);
                    siccc.setCoding(sicl);
                    sic.setCode(siccc);
                    Type siTiming = new org.hl7.fhir.r4.model.DateType();//assumption
                    siTiming.setId(eobSItiming);
                    sic.setTiming(siTiming);
                    billvc.setId(billextvc);
                    billext.setValue(billvc);
                    billextL.add(billext);
                    billvc.setId(billextvc2);
                    billext.setValue(billvc);
                    billextL.add(billext);
                    billper.setExtension(billextL);

                    org.hl7.fhir.r4.model.Money money = new org.hl7.fhir.r4.model.Money();

                    money.setValue(longmoney);
                    totAmtCmp.setAmount(money);

                    org.hl7.fhir.r4.model.Reference covref = new org.hl7.fhir.r4.model.Reference();
                    covref.setReference("Coverage/"+coverageid);
                    //covref.setDisplay("");


                    ExplanationOfBenefit.PaymentComponent paycomp = new ExplanationOfBenefit.PaymentComponent();
                    money.setValue(paymoney);
                    paycomp.setAmount(money);
                    eob.setPayment(paycomp);
                    eob.setBillablePeriod(billper);
                    claimRef.setReference("Claim/" + claimid);

                    eob.setClaim(claimRef);
                    insurC.setCoverage(covref);

                    patientReference2.setReference("Patient/" + patid.trim());
                    patientReference2.setDisplay(patname);
                    //clm_prcdr_cd
                    ExplanationOfBenefit.ProcedureComponent pc = new ExplanationOfBenefit.ProcedureComponent();
                    pc.setDate(prcdrdt);
                    pc.setSequence(Integer.parseInt(clmpseqnum));
                    //eob.addProcedure(pc);
                    pcL.add(pc);//
                    eob.setProcedure(pcL);

                    ItemsL.add(item);
                    eob.setItem(ItemsL);
                    eob.setPatient(patientReference2);

                    eob.setCareTeam(ctclist);


                    String eobStatus = rseteob.getString("eob_status").trim();
                    if (eobStatus.equals("0")) {
                        eob.setStatus(ExplanationOfBenefit.ExplanationOfBenefitStatus.ACTIVE);
                    } else if (eobStatus.equals("1")) {
                        eob.setStatus(ExplanationOfBenefit.ExplanationOfBenefitStatus.CANCELLED);
                    } else if (eobStatus.equals("2")) {
                        eob.setStatus(ExplanationOfBenefit.ExplanationOfBenefitStatus.DRAFT);
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    Date date = new Date();
                    String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(Calendar.getInstance().getTime());

                    sql = "insert into batch_log values ('" + timeStamp + "','eob','" + ex.toString() + "','" + cliniccount + "','" + praccount + "','" + patcount + "','" + claimcount + "','" + eobcount + "',false)";
                    System.out.println("The EOB error SQL is: " + sql + "");
                    Connection conntop18 = DriverManager.getConnection("jdbc:postgresql://3.236.102.222:5432/cclfdb", "postgres", "Dataqhealth1");
                    Statement stmt8 = conntop18.createStatement();
                    stmt8.executeQuery(sql);
                }

            } //end of eob while loop and incrementer

            eob.addIdentifier().setValue(claimIdent);
            eob.addSupportingInfo(sic);
            eob.addInsurance(insurC);
            eob.addTotal(totAmtCmp);
            eob.setType(etcco); // CLM_TYPE_CD from cclf1

            FhirApiReq geteobidCall = new FhirApiReq();
            boolean testeobident = geteobidCall.ApiGet(claimIdent, "ExplanationOfBenefit");
            if (testeobident == false) {

                serOrg = jsonparser.encodeResourceToString(eob);
                System.out.println(serOrg);

                //	ApiPost(serOrg, "ExplanationOfBenefit");
                FhirApiReq far = new FhirApiReq();
                //		far.ApiPost(serOrg, "ExplanationOfBenefit");


            }

            //end of while nested eob loop
        } catch (Exception ex) {
            ex.printStackTrace();
            Date date = new Date();
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(Calendar.getInstance().getTime());
            sql = "insert into batch_log values ('" + timeStamp + "','eob','" + ex.toString() + "','" + cliniccount + "','" + praccount + "','" + patcount + "','" + claimcount + "','" + eobcount + "',false)";
            System.out.println("The EOB error SQL is: " + sql + "");
            Connection conntop18 = DriverManager.getConnection("jdbc:postgresql://3.236.102.222:5432/cclfdb", "postgres", "Dataqhealth1");
            Statement stmt8 = conntop18.createStatement();
            stmt8.executeQuery(sql);
        }
    }


}
