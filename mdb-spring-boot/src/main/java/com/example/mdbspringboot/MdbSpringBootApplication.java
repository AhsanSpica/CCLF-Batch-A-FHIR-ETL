package com.example.mdbspringboot;


import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.Date;

import ca.uhn.fhir.model.dstu2.composite.CodeableConceptDt;
import org.hl7.fhir.dstu3.model.EligibilityResponse;
import org.hl7.fhir.r4.model.ExplanationOfBenefit.CareTeamComponent;
import org.hl7.fhir.r4.model.ExplanationOfBenefit.BenefitBalanceComponent;
import org.hl7.fhir.r4.model.Location.LocationStatus;
import org.hl7.fhir.r4.model.Type;
import org.hl7.fhir.r4.model.Enumerations;
import org.hl7.fhir.r4.model.Coverage;
import org.hl7.fhir.r4.model.Claim;
import org.hl7.fhir.r4.model.Claim.ClaimStatus;
import org.hl7.fhir.r4.model.ExplanationOfBenefit;
import org.hl7.fhir.r4.model.ExplanationOfBenefit.ExplanationOfBenefitStatus;
import org.json.JSONException;
import org.json.JSONObject;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;
import org.apache.http.HttpResponse;
import org.apache.http.client.ClientProtocolException;
import org.apache.http.client.HttpClient;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.HttpClientBuilder;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Practitioner;
import com.example.mdbspringboot.model.Encounter;
import org.hl7.fhir.r5.model.*;

//import com.example.mdbspringboot.model.*;

import org.hl7.fhir.r4.model.Patient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.hl7.fhir.r5.model.ContactPoint.ContactPointSystem.PHONE;
import static org.hl7.fhir.r5.model.ContactPoint.ContactPointUse.HOME;
//import org.springframework.cloud.client.ServiceInstance;
//import org.springframework.cloud.client.discovery.DiscoveryClient;

@SpringBootApplication
@EnableMongoRepositories
//@EnableAutoConfiguration(exclude={DataSourceAutoConfiguration.class})
//public class MdbSpringBootApplication{
public class MdbSpringBootApplication implements CommandLineRunner{
	private Map<String, Encounter> patientMap = new HashMap<String, Encounter>();

	@Autowired
	PatFHIRRepo patientRepository;
	//	@Autowired
//	PractitionerRepo practitionerRepository;
	@Autowired
	EncounterRepo encounterRepository;

	//@Autowired
//	ItemRepository groceryItemRepo;

//	@Autowired
//	CustomItemRepository customRepo;
//	List<GroceryItem> itemList = new ArrayList<GroceryItem>();


	public static void main(String[] args) {
		SpringApplication.run(MdbSpringBootApplication.class, args);
	}
	//	@Bean
//	public ServletRegistrationBean ServletRegistrationBean(){
//		ServletRegistrationBean registration=new ServletRegistrationBean(new SimpleRestfulServer(),"/*");
//		registration.setName("FhirServlet");
//		return registration;
//	}
	public void run (String... args)
	{
		FhirContext ctx = FhirContext.forR4();
		IParser jsonparser = ctx.newJsonParser();
		Patient patient = new Patient();
		String orgname="";
		String orgid="";
		int rowCount=0;
		int cliniccount = 0;
		int praccount = 0;
		int patcount = 0;
		int claimcount = 0;
		int eobcount = 0;
		String sql ="";
		DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");
		LocalDateTime now = LocalDateTime.now();
		org.hl7.fhir.r4.model.Meta clmeta = new org.hl7.fhir.r4.model.Meta() ;
		clmeta.setId("Batch: "+now);
		try{}
		catch(Exception ex){}
		try
		{
			Class.forName("org.postgresql.Driver");
			Connection conn = DriverManager.getConnection(
					"jdbc:postgresql://44.203.188.74:5432/dataqhealth",
			//"jdbc:postgresql://3.236.102.222:5432/cclfdb",
					"postgres", "Dataqhealth1");
			Statement stmt = conn.createStatement();
			//fetch list of prac
			List practlist = new LinkedList();
			List patlist = new LinkedList();
			List acolist = new LinkedList();
			List clinlist = new LinkedList();
			//fetching lists
			//fetching lists of clinic

			String clinsqlstr=" select distinct npi as location_identifier_value FROM public.npidata ";
			clinsqlstr +=" where npidata.entity_type_code ='2' and npi in (select DISTINCT fac_prvdr_npi_num from c_c_l_f1_s )";
			clinsqlstr +=" order by npi ";
			Statement stmta = conn.createStatement();
			ResultSet clinlistRS = stmta.executeQuery(clinsqlstr);
			while(clinlistRS.next()) { clinlist.add(clinlistRS.getString("location_identifier_value"));}


			//fetching lists of patient
			String patsqlstr= 	" select distinct bene_mbi_id from bene_prvdr_tax_a";
			patsqlstr+=	" where bene_mbi_id in (select DISTINCT bene_mbi_id from c_c_l_f1_s ) order by bene_mbi_id";
		//	Statement stmtb = conn.createStatement();
		//	ResultSet patlistRS = stmtb.executeQuery(patsqlstr);
		//	while(patlistRS.next()) { patlist.add(patlistRS.getString("bene_mbi_id"));}


			//fetching lists of generalpractitioner
			String pracsqlstr="select distinct rndrg_prvdr_npi_num from bene_prvdr_tax_a ";
			pracsqlstr+= " where rndrg_prvdr_npi_num in (select DISTINCT atndg_prvdr_npi_num from c_c_l_f1_s )";
			pracsqlstr+=" order by rndrg_prvdr_npi_num asc";
			//Statement stmtc = conn.createStatement();
		//	ResultSet praclistRS = stmtc.executeQuery(pracsqlstr);
		//	while(praclistRS.next()) { practlist.add(praclistRS.getString("rndrg_prvdr_npi_num"));}


			String patsql= " select Distinct";
			patsql+= 	" c8.bene_1st_name,";
			patsql+= 	" c8.bene_midl_name,";
			patsql+= 	" c8.bene_last_name,";
			patsql+= 	" c8.bene_mbi_id as patient_identifier_value,";
			patsql+= "c8.bene_fips_state_cd,";
			patsql+=  "c8.bene_zip_cd,";
			patsql+=  "c8.bene_dob,";
			patsql+= 	" c8.bene_sex_cd,";
			 patsql+= 	 "bene_race_cd,";
			 patsql+= 	" Coalesce (bene_death_dt,'1001-01-01') bene_death_dt,";

			patsql+= 	"Trim(c8.bene_line_1_adr) ||', ' || Trim(c8.bene_line_2_adr)||', ' ||Trim(c8.bene_line_3_adr)||', ' ||Trim(c8.bene_line_4_adr)||', ' ||Trim(c8.bene_line_5_adr)||', ' ||Trim(c8.bene_line_6_adr) bene_line_1_adr,";
			patsql+= 	" c8.geo_zip_plc_name,";
			patsql+= 	 "c8.geo_usps_state_cd,";
			patsql+= "Coalesce (c9.hicn_mbi_xref_ind,'') patient_identifier_system";
			patsql+=" from c_c_l_f8_s c8 left join c_c_l_f9_s c9 on c8.bene_mbi_id = c9.bene_mbi_id  where ";
			patsql+= " c8.bene_mbi_id in ";
			patsql+= " ( select DISTINCT bene_mbi_id from c_c_l_f1_s ";

//					 patsql+= " where rndrg_prvdr_npi_num= )";
//					 patsql+= " and bene_mbi_id=";

			//fetching lists of organization
			String sqlstr2="select aco_id from acos_2022 where aco_id in (select aco_id from c_c_l_f1_s order by aco_id asc) order by aco_id asc";
			Statement stmtd = conn.createStatement();
			ResultSet rset1 = stmtd.executeQuery(sqlstr2);
			while(rset1.next()) { acolist.add(rset1.getString("aco_id"));}


			String sqlprac= "select npi  as Practitioner_identifier_value, ";
			sqlprac+= "provider_last_name,";
			sqlprac+= " provider_first_name,";
			sqlprac+= "	 provider_middle_name,";
			sqlprac+= "	 provider_first_line_business_mailing_address,";
			sqlprac+= "	 provider_second_line_business_mailing_address,";
			sqlprac+= " provider_business_mailing_address_city_name,";
			sqlprac+= "	 provider_business_mailing_address_state_name,";
			sqlprac+= "	 provider_business_mailing_address_country_code,";
			sqlprac+= "	 provider_business_mailing_address_telephone_number,";
			sqlprac+= "	 provider_first_line_business_practice_location_address,";
			sqlprac+= "	 provider_business_practice_location_address_city_name,";
			sqlprac+= "	 provider_business_practice_location_address_state_name,";
			sqlprac+=	"	 provider_business_practice_location_address_postal_code,";
			sqlprac+=	 "provider_business_practice_location_address_country_code,";
			sqlprac+=	 "	 provider_business_practice_location_address_telephone_number,";
			sqlprac+=	 "	 provider_business_practice_location_address_fax_number,";
			sqlprac+=	 "	 provider_gender_code";
			sqlprac+=	 " FROM public.npidata";
			sqlprac+=	 " where";
			sqlprac+=	 " npidata.entity_type_code ='1' and ";
			//	 sqlprac+=	 "and npidata.npi = ";

//			String sqlEob = "select distinct cur_clm_uniq_id , clm_adjsmt_type_cd as eob_status,";
//			sqlEob+= "prvdr_oscar_num as eob_Identifier,";
//			sqlEob +="clm_type_cd,";
//			sqlEob	+= "clm_from_dt as billablePeriod_start, clm_thru_dt as billablePeriod_end,";
//			sqlEob	+= "clm_bill_fac_type_cd,";
//			sqlEob+=" clm_bill_clsfctn_cd, ";
//			sqlEob+= " COALESCE(prncpl_dgns_cd,admtg_dgns_cd,prncpl_dgns_cd, admtg_dgns_cd, 'N/A') as diagnosis_code, "	;
//			sqlEob	+= "admtg_dgns_cd,"	;
//			sqlEob	+= "clm_mdcr_npmt_rsn_cd,";
//			sqlEob	+= "clm_pmt_amt as Eob_payment_amount_value,";
//			sqlEob+=	 "clm_nch_prmry_pyr_cd,";
//			sqlEob	+= "prvdr_fac_fips_st_cd,";
//			sqlEob	+= "bene_ptnt_stus_cd,";
//			sqlEob	+= "dgns_drg_cd,";
//			sqlEob	+= "clm_op_srvc_type_cd,";
//			sqlEob	+=	 "fac_prvdr_npi_num as Eob_contained_identifier_value,";
//			sqlEob	+=		" oprtg_prvdr_npi_num as Eob_careTeam_provider_npi_op,";
//			sqlEob	+=	 "atndg_prvdr_npi_num as Eob_careTeam_provider_npi_atndg,";
//			sqlEob	+=		" othr_prvdr_npi_num as Eob_careTeam_provider_npi_oth,";
//			sqlEob	+=		" clm_adjsmt_type_cd ,";
//			sqlEob	+=	 "clm_efctv_dt as Eob_supportingInfo_timingDate,";
//			sqlEob	+=		" clm_admsn_type_cd as  Eob_supportingInfo_code_coding_code,";
//			sqlEob	+=	" clm_admsn_src_cd as supportingInfo_code_coding_code,";
//			sqlEob	+=		" clm_bill_freq_cd as Eob_billablePeriod_extension_valueCoding_code,";
//			sqlEob	+=	" clm_query_cd as Eob_billablePeriod_extension_valueCoding_code,";
//			sqlEob	+=		" dgns_prcdr_icd_ind as diagnosisCodeableConcept,";
//			sqlEob	+=	" clm_mdcr_instnl_tot_chrg_amt as total_amount_value,";
//			sqlEob	+=	 "clm_mdcr_ip_pps_cptl_ime_amt as benefitBalance_financial_usedMoney_value,";
//			sqlEob	+= "clm_oprtnl_ime_amt as extension_valueMoney_value,";
//			sqlEob	+=	 "clm_mdcr_ip_pps_dsprprtnt_amt	as benefitBalance_financial_usedMoney_value,";
//			sqlEob	+=	" clm_hipps_uncompd_care_amt as extension_valueMoney_value";
//			sqlEob	+= " from c_c_l_f1_s";
			String sqlEob = "select distinct c1.cur_clm_uniq_id , c1.clm_adjsmt_type_cd as eob_status,c1.prvdr_oscar_num as Eob_contained_identifier_value,";
			sqlEob+= "c1.cur_clm_uniq_id as eob_Identifier, c1.clm_oprtnl_ime_amt   extension_valueMoney_value1, ";
			sqlEob+= "	c1.clm_hipps_uncompd_care_amt as extension_valueMoney_value2,c1. clm_oprtnl_dsprprtnt_amt  as extension_valueMoney_value3,";
			sqlEob+= "	c1.clm_type_cd c1clm_type_cd,";
			sqlEob+= "	c1.clm_from_dt as billablePeriod_start, c1.clm_thru_dt as billablePeriod_end,";
			sqlEob+= "	c1.clm_bill_fac_type_cd c1billfactp,c1.clm_bill_clsfctn_cd c1billfac,";

			sqlEob+= "(c1.prncpl_dgns_cd) as prncpl_dgns_cd, (c1.admtg_dgns_cd) as admtg_dgns_cd,";
			sqlEob+= "c1.admtg_dgns_cd,c1.clm_mdcr_npmt_rsn_cd extarraycode,";
			sqlEob+= "		COALESCE(c1.clm_pmt_amt,'0') as Eob_payment_amount_value,";
			sqlEob+= "c1.clm_nch_prmry_pyr_cd clm_nch_prmry_pyr_cd_sicc,c1.prvdr_fac_fips_st_cd prvdr_fac_fips_st_cd,";
			sqlEob+= "		c1.bene_ptnt_stus_cd bene_ptnt_stus_cd, c1.dgns_drg_cd diagrgrscccode,";
			sqlEob+= "		c1.clm_op_srvc_type_cd clm_op_srvc_type_cd, c1.fac_prvdr_npi_num as Eob_contained_identifier_value2,";
			sqlEob+= "c1.oprtg_prvdr_npi_num as Eob_careTeam_provider_npi_op,";
			sqlEob+= "	c1.atndg_prvdr_npi_num as Eob_careTeam_provider_npi_atndg,";
			sqlEob+= "c1.othr_prvdr_npi_num as Eob_careTeam_provider_npi_oth,";
			sqlEob+= "	c1.clm_adjsmt_type_cd ,clm_efctv_dt as Eob_supportingInfo_timingDate,";
			sqlEob+= "c1.clm_admsn_type_cd as  siccc_admsn_type,";
			sqlEob+= "	c1.clm_admsn_src_cd as siccc_admsn_src,";
			sqlEob+= "c1.clm_bill_freq_cd as Eob_SI_Coding,";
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
				//	sqlEob2	+= 	" from c_c_l_f2_s c2 where";

//			String sqlEob2 = "select distinct cclf_identifier,cur_clm_uniq_id, bene_mbi_id,clm_type_cd as Eob_type_coding_code,";
//			sqlEob2	+= 	" clm_line_from_dt as Eob_item_servicedPeriod_start,";
//			sqlEob2	+= 		 "clm_line_thru_dt as Eob_item_servicedPeriod_end ,clm_line_prod_rev_ctr_cd as Eob_item_revenue_coding_code,";
//			sqlEob2	+= 	 "clm_line_instnl_rev_ctr_dt Eob_item_servicedDate,clm_line_hcpcs_cd as Eob_item_productOrService_coding_code,";
//			sqlEob2	+= 	" prvdr_oscar_num EOB_ident,	clm_from_dt as Eob_billablePeriod_start,clm_thru_dt as Eob_billablePeriod_end,";
//			sqlEob2	+= 		" clm_line_srvc_unit_qty as Eob_item_quantity_value,";
//			sqlEob2	+= 		" clm_line_cvrd_pd_amt as Eob_item_adjudication_amount_value,";
//			sqlEob2	+= 		" hcpcs_1_mdfr_cd as Eob_item_modifier_coding_code1,";
//			sqlEob2	+= 			" hcpcs_2_mdfr_cd as Eob_item_modifier_coding_code2,";
//			sqlEob2	+= 		 "hcpcs_3_mdfr_cd as Eob_item_modifier_coding_code3,";
//			sqlEob2	+= 		" hcpcs_4_mdfr_cd, 	hcpcs_5_mdfr_cd,";
//			sqlEob2	+= 		" clm_rev_apc_hipps_cd as Eob_item_revenue_coding_code from c_c_l_f2_s where";
			//	 bene_mbi_id ='4AX0V51KF31' and cur_clm_uniq_id='0067126075589'


			String sqlclinic=	 "select  npi as  location_identifier_value,  provider_organization_name,";
			sqlclinic+=	 "provider_business_mailing_address_telephone_number,";
			sqlclinic+=" provider_business_practice_location_address_telephone_number,";
			sqlclinic+=	" provider_first_line_business_mailing_address,";
			sqlclinic+=	" provider_second_line_business_mailing_address, ";
			sqlclinic+= "provider_business_mailing_address_city_name,";
			sqlclinic+=		" provider_business_mailing_address_state_name,";
			sqlclinic+=		" provider_business_mailing_address_country_code,";
			sqlclinic+=		" provider_business_mailing_address_telephone_number,";
			sqlclinic+=		" provider_first_line_business_practice_location_address,";
			sqlclinic+=		" provider_business_practice_location_address_city_name,";
			sqlclinic+=		" provider_business_practice_location_address_state_name,";
			sqlclinic+=		" provider_business_practice_location_address_postal_code,";
			sqlclinic+=		" provider_business_practice_location_address_country_code,";
			sqlclinic+=		 "provider_business_practice_location_address_telephone_number,";
			sqlclinic+=		" provider_business_practice_location_address_fax_number ";
			sqlclinic+=	 "FROM public.npidata";
			sqlclinic+=	" where ";
			sqlclinic+= " npidata.entity_type_code ='2' ";
			sqlclinic+= " and npidata.npi in (select distinct co.fac_prvdr_npi_num from public.c_c_l_f1_s co ";
			// sqlclinic+="where co.aco_id='A3886') and npidata.npi=";

			//query for organization
			String sqlstr ="select aco_id organization_identifier_value,";
			sqlstr +=	" aco_exec_phone  as organization_contact_telecom,";
			sqlstr +=	" aco_address   as organization_addressline,";
			sqlstr += " aco_exec_email   as organization_contact_email,";
			sqlstr +=	"aco_exec_name 	  as organization_contact_name,";
			sqlstr += " aco_public_name   as organization_name,";
			sqlstr +=	" aco_public_email, aco_public_phone  from acos_2022";
			sqlstr += " where aco_id in (Select distinct aco_id from c_c_l_f1_s)";
			sqlstr +="union";
			sqlstr += " select aco_id organization_identifier_value,";
			sqlstr += " aco_exec_phone  as organization_contact_telecom,";
			sqlstr +=	" aco_address   as organization_addressline,";
			sqlstr += " aco_exec_email   as organization_contact_email,";
			sqlstr +=	" aco_exec_name 	  as organization_contact_name,";
			sqlstr += " aco_public_name   as organization_name,";
			sqlstr +=	" aco_public_email, aco_public_phone  from acos_2019";
			sqlstr += " where aco_id in (Select distinct aco_id from c_c_l_f1_s)";
			String serOrg ="";
		//	for (int i = 0; i < acolist.size(); i++)
			//{
			//	String orgindent= acolist.get(i).toString();
			//	 sql = sqlstr+" '"+acolist.get(i).toString()+"'";

				System.out.println(" organization SQL : " + sqlstr + "\n");
				//Connection conntop13 = DriverManager.getConnection("jdbc:postgresql://3.236.102.222:5432/cclfdb","postgres", "Dataqhealth1");



						Statement stmt2 = conn.createStatement();
						ResultSet rset = stmt2.executeQuery(sql);
				org.hl7.fhir.r4.model.ContactPoint cp = new org.hl7.fhir.r4.model.ContactPoint();
				cp.setRank(1);
				Organization.OrganizationContactComponent occ = new Organization.OrganizationContactComponent();
				org.hl7.fhir.r4.model.HumanName contactname = new  org.hl7.fhir.r4.model.HumanName();
				org.hl7.fhir.r4.model.StringType strname = new  org.hl7.fhir.r4.model.StringType();
				org.hl7.fhir.r4.model.Address address = new  org.hl7.fhir.r4.model.Address();
				Organization organization = new Organization();
				while(rset.next()) {
//
//						organization.clearUserData(orgname);
						organization.setMeta(clmeta);
						organization.addIdentifier().setValue(rset.getString("organization_identifier_value"));
						String orgident = rset.getString("organization_identifier_value");

					FhirApiReq apiCall2= new FhirApiReq();
				//	boolean orgbool= apiCall2.ApiGet(orgident,"Organization");
				//	boolean orgbool= apiCall2.ApiGet("A3886","Organization");
					boolean orgbool=false;

					if (orgbool == true) {
				//		orgid=apiCall2.ApiGetid(orgident, "Organization");
						//	orgid=apiCall2.ApiGetid("A3886", "Organization");
					}
//
					if (orgbool == false) {
						organization.setName(rset.getString("organization_name"));
						orgname = rset.getString("organization_name");
						cp.setValue(rset.getString("organization_contact_telecom"));
						//organization.setTelecom(Arrays.asList(cp));
						address.addLine(rset.getString("organization_addressline"));
						organization.addAddress(address);
						strname.setValue(rset.getString("organization_contact_name"));
						contactname.setGiven(Arrays.asList(strname));
						occ.addTelecom(cp);
						occ.setName(contactname);
						organization.addContact(occ);
						 serOrg = jsonparser.encodeResourceToString(organization);
						System.out.println(serOrg);
						FhirApiReq far1 = new FhirApiReq();
						//		far.ApiPost
						orgid = far1.ApiPost(serOrg, "Organization");
					}
					for (int j = 0; j < clinlist.size(); j++) { //edited to start at 01/04/22 from 4:27 at 20 clinic count
		//sql = sqlclinic + " where co.aco_id='" + orgident + "') and npidata.npi=" + " '" + clinlist.get(j).toString() + "'";
						sql = sqlclinic + " where co.aco_id='A3886') and npidata.npi=" + " '" + clinlist.get(j).toString() + "'";

						String clinicident =clinlist.get(j).toString();
		System.out.println("location clinic SQL: " + sql + "\n");
	//	Connection conntop11 = DriverManager.getConnection("jdbc:postgresql://3.236.102.222:5432/cclfdb","postgres", "Dataqhealth1");
					//	cliniccount++;
		Statement stmt3 = conn.createStatement();
		ResultSet rsetclin = stmt3.executeQuery(sql);
		org.hl7.fhir.r4.model.ContactPoint cp1 = new org.hl7.fhir.r4.model.ContactPoint();
		cp1.setRank(1);
		org.hl7.fhir.r4.model.Address address1 = new org.hl7.fhir.r4.model.Address();
		org.hl7.fhir.r4.model.Location location = new org.hl7.fhir.r4.model.Location();
		org.hl7.fhir.r4.model.Reference reference = new org.hl7.fhir.r4.model.Reference();
						FhirApiReq apiCall= new FhirApiReq();
					//	boolean clinicbool = false;
						boolean clinicbool= apiCall.ApiGet(clinicident,"Location");
						String clinicid="";

		try{	while (rsetclin.next()) {
			if (clinicbool == true) {
				clinicid=apiCall.ApiGetid(clinicident, "Location");
			}

			if (clinicbool == false) {
				cliniccount=j;

				location.setMeta(clmeta);
				location.setStatus(LocationStatus.ACTIVE);
				location.addIdentifier().setValue(rsetclin.getString("location_identifier_value"));
				String clinIdent = rsetclin.getString("location_identifier_value");
				location.setName(rsetclin.getString("provider_organization_name"));
				cp.setValue(rsetclin.getString("provider_business_practice_location_address_telephone_number"));
				address.addLine(rsetclin.getString("provider_first_line_business_practice_location_address"));
				address.setCity(rsetclin.getString("provider_business_practice_location_address_city_name"));
				address.setState(rsetclin.getString("provider_business_practice_location_address_state_name"));
				address.setPostalCode(rsetclin.getString("provider_business_practice_location_address_postal_code"));
				location.addTelecom(cp);
				location.setAddress(address1);
				reference.setReference("Organization/" + orgid);
				reference.setDisplay(orgname);
				location.setManagingOrganization(reference);
				serOrg = jsonparser.encodeResourceToString(location);
				System.out.println(serOrg);
				FhirApiReq far2 = new FhirApiReq();
				clinicid=far2.ApiPost(serOrg, "Location");
			}//end of clinic for loop

			//praclist loop
			//for (i = 307; i < practlist.size(); i++) // 307 mark at 12:06 am 08/03/22
			//	for ( i = 0; i < 5; i++)
			//	{
			//sql = sqlprac + " '" + practlist.get(i).toString() + "'";
			sql = sqlprac + " npidata.npi in (Select atndg_prvdr_npi_num from c_c_l_f1_s where fac_prvdr_npi_num ='" + clinicident + "')";

			System.out.println("The practitioner sql : " + sql + "\n");
			//Connection conntop10 = DriverManager.getConnection("jdbc:postgresql://3.236.102.222:5432/cclfdb","postgres", "Dataqhealth1");
			Statement stmt4 = conn.createStatement();
			ResultSet rsetprac = stmt4.executeQuery(sql);
			System.out.println("The clinic count : " + cliniccount + "\n");

			try {
				while (rsetprac.next()) {
					org.hl7.fhir.r4.model.ContactPoint cp2 = new org.hl7.fhir.r4.model.ContactPoint();
					org.hl7.fhir.r4.model.Address address2 = new org.hl7.fhir.r4.model.Address();
					Practitioner practitioner = new Practitioner();
					org.hl7.fhir.r4.model.HumanName contactname2 = new org.hl7.fhir.r4.model.HumanName();
					//clinIdent
					String pracid = "0";
					String pname = "";
					String pracnpi = rsetprac.getString("Practitioner_identifier_value");
					boolean testident =false;
					 testident = apiCall.ApiGet(pracnpi, "Practitioner");

					if (testident == true) {
						pracid=apiCall.ApiGetid(pracnpi, "Practitioner");
					}

					if (testident == false) {
						praccount++;
						practitioner.setActive(true);
						cp2.setRank(1);
						practitioner.addIdentifier().setValue(rsetprac.getString("Practitioner_identifier_value"));
						pname = rsetprac.getString("provider_first_name") + " " + rsetprac.getString("provider_middle_name") + " " + rsetprac.getString("provider_last_name");
						contactname2.addGiven(pname);
						practitioner.addName(contactname2);
						cp.setValue(rsetprac.getString("provider_business_practice_location_address_telephone_number"));
						address2.addLine(rsetprac.getString("provider_first_line_business_practice_location_address"));
						address2.setCity(rsetprac.getString("provider_business_practice_location_address_city_name"));
						address2.setState(rsetprac.getString("provider_business_practice_location_address_state_name"));
						address2.setPostalCode(rsetprac.getString("provider_business_practice_location_address_postal_code"));
						practitioner.addTelecom(cp);
						practitioner.setAddress(Arrays.asList(address1));
						practitioner.setMeta(clmeta);
						serOrg = jsonparser.encodeResourceToString(practitioner);
						System.out.println(serOrg);
						FhirApiReq far2 = new FhirApiReq();

						pracid = far2.ApiPost(serOrg, "Practitioner");
					}//end of prac if condition

					System.out.println("The practitioner/provider count : " + praccount +" within clinic count " +cliniccount +"\n");
					//	for (i = 0; i < 1; i++) {
					//sql = patsql + " where atndg_prvdr_npi_num= '" + pracnpi + "' )" + " and bene_mbi_id=" + " '" + patlist.get(i).toString() + "'";
					sql = patsql + " where atndg_prvdr_npi_num= '" + pracnpi + "' and fac_prvdr_npi_num = '" + clinicident + "') order by c8.bene_mbi_id asc";
					System.out.println("The patient SQL is: " + sql + "");
					//Connection conntop9 = DriverManager.getConnection("jdbc:postgresql://3.236.102.222:5432/cclfdb","postgres", "Dataqhealth1");
					Statement stmt5 = conn.createStatement();
					ResultSet rsetpat = stmt5.executeQuery(sql);
					ResultSetMetaData rsmd = rsetpat.getMetaData();
					int columnsNumber = rsmd.getColumnCount();
					//Date date2 = new Date();
					//date2.
					//			String sDate1="31/12/1998";
					//Date date1=new SimpleDateFormat("dd/MM/yyyy").parse(sDate1);
					try {
						String patname = "";
						while (rsetpat.next()) {

							org.hl7.fhir.r4.model.ContactPoint cp3 = new org.hl7.fhir.r4.model.ContactPoint();
							org.hl7.fhir.r4.model.Address address3 = new org.hl7.fhir.r4.model.Address();
							Patient patient1 = new Patient();
							org.hl7.fhir.r4.model.HumanName patientName = new org.hl7.fhir.r4.model.HumanName();
							org.hl7.fhir.r4.model.Reference pracreference = new org.hl7.fhir.r4.model.Reference();
							org.hl7.fhir.r4.model.Reference orgreference = new org.hl7.fhir.r4.model.Reference();

							String patident = rsetpat.getString("Patient_identifier_value");
							FhirApiReq getidCall = new FhirApiReq();
							boolean boolpat =false;
							 boolpat = getidCall.ApiGet(patident, "Patient");

							String patid = "1";

							if (boolpat == true) {
								patid=getidCall.ApiGetid(patident, "Patient");
							}


		if (boolpat == false) {
			patcount++;
			cp3.setRank(1);
			patient1.setMeta(clmeta);
			patient1.setActive(true);
			String patsys= rsetpat.getString("patient_identifier_system");
			patient1.addIdentifier().setSystem(patsys.trim())
					.setValue(rsetpat.getString("Patient_identifier_value"));

			String patfirst = rsetpat.getString("bene_1st_name").trim();
			String patmid = rsetpat.getString("bene_midl_name").trim();
			String patlast = rsetpat.getString("bene_midl_name").trim();
			patname = patfirst + " " + patmid + " " + patlast;
			patientName.addGiven(patname);
			patientName.setFamily(rsetpat.getString("bene_last_name").trim());
			if (patlast == null || patlast.isEmpty() || patlast == "") {
				patientName.setUse(org.hl7.fhir.r4.model.HumanName.NameUse.USUAL);
			} else {
				patientName.setUse(org.hl7.fhir.r4.model.HumanName.NameUse.OFFICIAL);
			}
			patient1.addName(patientName);
			//cp.setValue(rsetpat.getString("provider_business_practice_location_address_telephone_number"));
			address3.addLine(rsetpat.getString("bene_line_1_adr").trim());
			address3.setCity(rsetpat.getString("geo_zip_plc_name").trim());//GEO_ZIP_PLC_NAME//

			address3.setState(rsetpat.getString("bene_fips_state_cd").trim());//BENE_FIPS_STATE_CD//previously geo_usps_state_cd

			address3.setPostalCode(rsetpat.getString("bene_zip_cd").trim());//bene_zip_cd
			String sDate1 = rsetpat.getString("bene_dob").trim();
			Date date1 = new SimpleDateFormat("yyyy-mm-dd").parse(sDate1);
			patient1.setBirthDate(date1);
			String sex_cd = rsetpat.getString("bene_sex_cd").trim();
			if (sex_cd.equals("1")) {
				sex_cd = "male";
			} else {
				sex_cd = "female";
			}
			String patdecdate = rsetpat.getString("bene_death_dt").trim();
			org.hl7.fhir.r4.model.DateType datetype = new org.hl7.fhir.r4.model.DateType();
			Date perdate = new SimpleDateFormat("yyyy-mm-dd").parse(patdecdate);

			datetype.setValue(perdate);
			Type patdeceased = new org.hl7.fhir.r4.model.BooleanType();
			if (patdecdate != "1001-01-01")
			{
			patdeceased.setId("True");
			patient1.setDeceased(patdeceased);
			}
		//	patient1.setDeceased(datetype);
			List<org.hl7.fhir.r4.model.Extension> patextL = new ArrayList<org.hl7.fhir.r4.model.Extension>();
			org.hl7.fhir.r4.model.Extension patext = new org.hl7.fhir.r4.model.Extension();
			Type patraceval = new org.hl7.fhir.r4.model.CodeableConcept();
			patraceval.setId(rsetpat.getString("bene_race_cd").trim());//c8.bene_race_cd

			patext.setId("bene_race_cd");//c8.bene_race_cd
			patext.setValue(patraceval);
			patextL.add(patext);
            patient1.setExtension(patextL);

			patient1.setGender(Enumerations.AdministrativeGender.fromCode(sex_cd));
			patient1.addAddress(address2);
			pracreference.setReference("Practitioner/" + pracid);
			pracreference.setDisplay(pname);
			orgreference.setReference("Organization/" + orgid);
			orgreference.setDisplay(orgname);
			patient1.setManagingOrganization(orgreference);
			patient1.addGeneralPractitioner(pracreference);
			serOrg = jsonparser.encodeResourceToString(patient1);
			System.out.println(serOrg);
			FhirApiReq far3 = new FhirApiReq();
			patid = far3.ApiPost(serOrg, "Patient");
		}//end of if condition for patient if it alrady exists
							System.out.println(" THe patient count "+patcount+" within practitioner/provider count : " + praccount +" within clinic count " +cliniccount +"\n");

								/// for nested claim
							sql = "select distinct fac_prvdr_npi_num clinic_npi, c8.BENE_ORGNL_ENTLMT_RSN_CD cov_ext1, BENE_ENTLMT_BUYIN_IND cov_ext2,";
							sql +=	"atndg_prvdr_npi_num doc_npi, cur_clm_uniq_id Claim_Identifier  ,c8.bene_mdcr_stus_cd";
							sql +=" Cov_ext_valcd, c8.bene_dual_stus_cd Cov_ext_valcd2, c8.eligibility_status exten_id ,COALESCE";
							sql +=	"(c8.bene_part_a_enrlmt_bgn_dt,'1001-01-01')";
							sql +=	"cov_start_dt_a,c8.bene_part_b_enrlmt_bgn_dt cov_start_dt_b  from c_c_l_f1_s c1 left join c_c_l_f8_s c8";
							sql +="  on c1.bene_mbi_id=c8.bene_mbi_id ";
							sql += " where c1.bene_mbi_id ='" + patident + "' ";
							sql += " and c1.atndg_prvdr_npi_num ='" + pracnpi + "' and c1.fac_prvdr_npi_num = '" + clinicident + "' order by cur_clm_uniq_id asc";
							System.out.println("The claim SQL is: " + sql + "");
							//Connection conntop8 = DriverManager.getConnection("jdbc:postgresql://3.236.102.222:5432/cclfdb","postgres", "Dataqhealth1");
							Statement stmt6 = conn.createStatement();
							ResultSet rsetclaim = stmt6.executeQuery(sql);
							//Beneficiary Medicare Status Code BENE_MDCR_STUS_CD
							//BENE_DUAL_STUS_CD	Beneficiary Dual Status Code
							try {
								while (rsetclaim.next()) {
									String claimIdent = rsetclaim.getString("Claim_Identifier");
									String coverageIdent = rsetclaim.getString("Claim_Identifier");
									FhirApiReq getclmidCall = new FhirApiReq();
									boolean testclmident = false;
										 testclmident = getclmidCall.ApiGet(claimIdent, "Claim");
									String claimid = "1";
									String coverageid= "";

									if (testclmident == true) {
												claimid=getidCall.ApiGetid(claimIdent, "Claim");
										coverageid=claimid;
									}

									if (testclmident == false) {
										claimcount++;
										Claim claim = new Claim();
										Coverage coverage = new Coverage();
										org.hl7.fhir.r4.model.Contract contract = new org.hl7.fhir.r4.model.Contract();
										contract.addIdentifier().setValue(rsetclaim.getString("Claim_Identifier"));
										contract.addAlias("coverage/part-a");

										claim.setMeta(clmeta);
										coverage.setMeta(clmeta);


										claim.addIdentifier().setValue(rsetclaim.getString("Claim_Identifier"));
										coverage.addIdentifier().setValue(rsetclaim.getString("Claim_Identifier"));
										coverage.setStatus(Coverage.CoverageStatus.ACTIVE);
										claim.setStatus(ClaimStatus.ACTIVE);
										org.hl7.fhir.r4.model.Reference patientReference = new org.hl7.fhir.r4.model.Reference();
										org.hl7.fhir.r4.model.Reference providerreference = new org.hl7.fhir.r4.model.Reference();
										providerreference.setReference("Practitioner/" + pracid.trim());
										providerreference.setDisplay(pname);
										patientReference.setReference("Patient/" + patid.trim());
										patientReference.setDisplay(patname);
										claim.setPatient(patientReference);
										claim.setProvider(providerreference);
										coverage.setBeneficiary(patientReference);
										org.hl7.fhir.r4.model.CodeableConcept covrelcode= new org.hl7.fhir.r4.model.CodeableConcept();
										org.hl7.fhir.r4.model.Coding relcoding = new org.hl7.fhir.r4.model.Coding();
										relcoding.setDisplay("Self");
										covrelcode.addCoding(relcoding);
										Coverage.ClassComponent covcc= new Coverage.ClassComponent();
										org.hl7.fhir.r4.model.Reference conref = new org.hl7.fhir.r4.model.Reference();
										org.hl7.fhir.r4.model.Reference payorref = new org.hl7.fhir.r4.model.Reference();
										payorref.setDisplay("Centers for Medicare and Medicaid Services");
										//	conref.setReference();
										conref.setDisplay("coverage/part-a");
										covcc.setValue("Part_A");

										org.hl7.fhir.r4.model.Period covperiod = new org.hl7.fhir.r4.model.Period();
										Date perdate = new SimpleDateFormat("yyyy-mm-dd").parse(rsetclaim.getString("cov_start_dt_a"));
										covperiod.setStart(perdate);
										coverage.setPeriod(covperiod);

										org.hl7.fhir.r4.model.Extension covext = new org.hl7.fhir.r4.model.Extension();
										org.hl7.fhir.r4.model.Extension covext2 = new org.hl7.fhir.r4.model.Extension();
										org.hl7.fhir.r4.model.Extension covext3 = new org.hl7.fhir.r4.model.Extension();
										org.hl7.fhir.r4.model.Extension covext4 = new org.hl7.fhir.r4.model.Extension();

										List<org.hl7.fhir.r4.model.Extension> covextl = new ArrayList<org.hl7.fhir.r4.model.Extension>();
										Type covextval = new org.hl7.fhir.r4.model.CodeableConcept();
										Type covextval2 = new org.hl7.fhir.r4.model.CodeableConcept();
										Type covextval3 = new org.hl7.fhir.r4.model.CodeableConcept();
										Type covextval4 = new org.hl7.fhir.r4.model.CodeableConcept();

										covextval.setId(rsetclaim.getString("Cov_ext_valcd"));
										covext.setValue(covextval);
										covext.setId(rsetclaim.getString("exten_id"));
										covextl.add(covext);

										covextval2.setId(rsetclaim.getString("Cov_ext_valcd2"));
										covext2.setId("Beneficiary Dual Status Code");
										covext2.setValue(covextval2);
										covextl.add(covext2);
										covextval3.setId(rsetclaim.getString("cov_ext1"));
										covext3.setId("Beneficiary Original Entitlement Reason Code");
										covext3.setValue(covextval3);
										covextl.add(covext3);
										covextval4.setId(rsetclaim.getString("cov_ext2"));
										covext4.setId("Beneficiary Entitlement Buy-in Indicator");
										covext4.setValue(covextval4);
										covextl.add(covext4);
										sql="SELECT ";
										sql+= "round(count(c_c_l_f8_s.bene_mbi_id )*1.0 /12,3) as person_years,";
										sql+= " c_c_l_f8_s.bene_mbi_id as mbi, c_c_l_f8_s.year as cov_year";
										sql+= " FROM c_c_l_f8_s";
										sql+= " WHERE";
										sql+= " c_c_l_f8_s.bene_mbi_id ='" + patident + "'";
										sql+= " AND runout = FALSE";
										sql+= " AND c_c_l_f8_s.bene_entlmt_buyin_ind in('C', '3')";
										sql+=" GROUP BY ";
										sql+=" c_c_l_f8_s.bene_mbi_id,c_c_l_f8_s.year";
										Statement newstmt9 = conn.createStatement();
										ResultSet rsetcov = newstmt9.executeQuery(sql);
										String covyr,persyr= "";

										try{
											while (rsetcov.next())
											{
												org.hl7.fhir.r4.model.Extension covextcalc = new org.hl7.fhir.r4.model.Extension();
												Type covextval7 = new org.hl7.fhir.r4.model.CodeableConcept();
												covyr="";
												persyr= "";
												covyr= rsetcov.getString("cov_year");
												covextcalc.setId("Person_Years - "+covyr);
												persyr=rsetcov.getString("person_years");
												covextval7.setId(persyr);
												covextcalc.setValue(covextval7);
												covextl.add(covextcalc);
											}

										}
										catch(Exception ex )
										{
											System.out.println(ex.getMessage());

										}

										coverage.addPayor(payorref);
										coverage.setRelationship(covrelcode);
										coverage.addContract(conref);
										coverage.addClass_(covcc);

										coverage.setExtension(covextl);

				//coverage.addContract(conref);

		serOrg = jsonparser.encodeResourceToString(claim);
		System.out.println(serOrg);
		String serOrg2 = jsonparser.encodeResourceToString(coverage);
		System.out.println(serOrg2);
										FhirApiReq far4 = new FhirApiReq();
		claimid = far4.ApiPost(serOrg, "Claim");
		coverageid= far4.ApiPost(serOrg2, "Coverage");

		System.out.println("The Claim count "+claimcount+" within patient count "+patcount+" within practitioner/provider count : " + praccount +" within clinic count " +cliniccount +"\n");


		//String cclf1q = sqlEob + " where c1.bene_mbi_id ='"+patident+"' and c1.cur_clm_uniq_id ='" +claimIdent+"' and c1.atndg_prvdr_npi_num ='" +pracnpi+"' order by c1.cur_clm_uniq_id asc";
		//	String cclf2q = sqlEob2 + " c2.bene_mbi_id ='"+patident+"' and c2.cur_clm_uniq_id ='" +claimIdent+"' order by c2.cur_clm_uniq_id asc";
		//sql="Select  table_a.*,table_b.* from ("+cclf1q+") as table_a,("+cclf2q+")  as table_b";
		String sqlEob3 = ",COALESCE(c3.clm_type_cd,'') c3clm_type_cd,COALESCE(c3.clm_val_sqnc_num,'0') as c3sqnc_num,";
		sqlEob3 += "COALESCE(c3.clm_prcdr_cd,'') c3clm_prcdr_cd, COALESCE(c3.clm_prcdr_prfrm_dt,'0000-00-00') as c3procprmdt," +
				"COALESCE(c3.prvdr_oscar_num,'') c3prvdr_oscar_num,";
		sqlEob3 += "c3.clm_from_dt,c3.clm_thru_dt,	COALESCE(c3.dgns_prcdr_icd_ind,'') as diagnosis_code3,";

		sqlEob3 += "COALESCE(c4.clm_type_cd,'') as c4clm_type_cd,COALESCE(c4.clm_prod_type_cd,'') as c4prod_type,";
		sqlEob3 += "COALESCE(c4.clm_val_sqnc_num,'0') as c4sqnc_num,COALESCE(c4.clm_dgns_cd,'') as c4dgnscd,";
		sqlEob3 += "c4.prvdr_oscar_num,c4.clm_from_dt,c4.clm_thru_dt,COALESCE(c4.clm_poa_ind,'') as c4diagext	,";
		sqlEob3 += "COALESCE(c4.dgns_prcdr_icd_ind,'') as diagnosis_code4 ";

		sql = sqlEob + sqlEob2 + sqlEob3 + " from c_c_l_f1_s c1 left join c_c_l_f2_s c2 on ";
		sql += "c1.bene_mbi_id=c2.bene_mbi_id and  c1.cur_clm_uniq_id=c2.cur_clm_uniq_id ";
		sql += " left join c_c_l_f3_s c3 on";
		sql += "  c1.bene_mbi_id=c3.bene_mbi_id and  c1.cur_clm_uniq_id=c3.cur_clm_uniq_id ";
		sql += "  left join c_c_l_f4_s c4  on";
		sql += " c1.bene_mbi_id=c4.bene_mbi_id and  c1.cur_clm_uniq_id=c4.cur_clm_uniq_id ";
		sql += " where ";
		sql += " c1.bene_mbi_id ='" + patident + "' and c1.cur_clm_uniq_id  ='" + claimIdent + "' and";
		sql += " c1.atndg_prvdr_npi_num  ='" + pracnpi + "'  ";
		//	sql+=	"and	c2.bene_mbi_id ='"+patident+"' and c2.cur_clm_uniq_id  ='" +claimIdent+"' and" ;
		//sql+=	"	c3.bene_mbi_id ='"+patident+"' and c3.cur_clm_uniq_id  ='" +claimIdent+"' and" ;
		//	sql+=	"	c4.bene_mbi_id ='"+patident+"' and c4.cur_clm_uniq_id  ='" +claimIdent+"' " ;

		System.out.println("The EOB SQL is: " + sql + "");
		//	Connection conntop6 = DriverManager.getConnection("jdbc:postgresql://3.236.102.222:5432/cclfdb","postgres", "Dataqhealth1");
		Statement stmt7 = conn.createStatement();
		ResultSet rseteob = stmt7.executeQuery(sql);
		ExplanationOfBenefit eob = new ExplanationOfBenefit();

					org.hl7.fhir.r4.model.CodeableConcept eobprccd = new org.hl7.fhir.r4.model.CodeableConcept();
					List<ExplanationOfBenefit.ProcedureComponent> pcL = new ArrayList <ExplanationOfBenefit.ProcedureComponent>();
					List<ExplanationOfBenefit.DiagnosisComponent> ldc = new ArrayList<>();
						List<ExplanationOfBenefit.ItemComponent> ItemsL = new ArrayList<ExplanationOfBenefit.ItemComponent>();
					ExplanationOfBenefit.SupportingInformationComponent sic = new ExplanationOfBenefit.SupportingInformationComponent();
					ExplanationOfBenefit.InsuranceComponent insurC= new ExplanationOfBenefit.InsuranceComponent();
					ExplanationOfBenefit.TotalComponent totAmtCmp = new ExplanationOfBenefit.TotalComponent();
					org.hl7.fhir.r4.model.CodeableConcept etcco = new org.hl7.fhir.r4.model.CodeableConcept();
					ExplanationOfBenefit.ProcedureComponent eobprcc = new ExplanationOfBenefit.ProcedureComponent();
					List<org.hl7.fhir.r4.model.CodeableConcept> procL = new ArrayList<org.hl7.fhir.r4.model.CodeableConcept>();
					org.hl7.fhir.r4.model.Coding prccoding = new org.hl7.fhir.r4.model.Coding();
                    List<org.hl7.fhir.r4.model.CodeableConcept> diagtpL = new ArrayList<org.hl7.fhir.r4.model.CodeableConcept>();
					org.hl7.fhir.r4.model.CodeableConcept prccd = new org.hl7.fhir.r4.model.CodeableConcept();
					List<org.hl7.fhir.r4.model.CodeableConcept> eobprctpL = new ArrayList<org.hl7.fhir.r4.model.CodeableConcept>();
					List<org.hl7.fhir.r4.model.Coding> eobcodingtpL = new ArrayList<org.hl7.fhir.r4.model.Coding>();
					ExplanationOfBenefit.DiagnosisComponent diagnosis = new ExplanationOfBenefit.DiagnosisComponent();
					ExplanationOfBenefit.DiagnosisComponent prdiagnosis = new ExplanationOfBenefit.DiagnosisComponent();
					ExplanationOfBenefit.DiagnosisComponent addiagnosis = new ExplanationOfBenefit.DiagnosisComponent();
					org.hl7.fhir.r4.model.Coding coding = new org.hl7.fhir.r4.model.Coding();

					String c3clm_prcdr_cd ="";

											try {
						while (rseteob.next()) {
							try {   //within while iteration
								List<CareTeamComponent> ctclist = new ArrayList<CareTeamComponent>();
								List<org.hl7.fhir.r4.model.Extension> billextL = new ArrayList<org.hl7.fhir.r4.model.Extension>();
								List<org.hl7.fhir.r4.model.Coding> sicl = new ArrayList<org.hl7.fhir.r4.model.Coding>();
								List<org.hl7.fhir.r4.model.Coding> eobtpl = new ArrayList<org.hl7.fhir.r4.model.Coding>();
								List<BenefitBalanceComponent> bbL = new ArrayList<BenefitBalanceComponent>();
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
						String eobSIcode5 = rseteob.getString("bene_ptnt_stus_cd").trim();//Beneficiary Patient Status Code	bene_ptnt_stus_cd "supportingInfo_code_coding_code";
						String eobSIcode6 = rseteob.getString("Eob_SI_Coding").trim();//CLM_BILL_FREQ_CD Claim Bill Frequency Code "supportingInfo_code_coding_code";

						String prfac = rseteob.getString("prvdr_fac_fips_st_cd").trim(); //no method found
						String c1billfactp = rseteob.getString("c1billfactp").trim();
						String c1ext2 = rseteob.getString("extarraycode").trim();//clm_mdcr_npmt_rsn_cd eob extesnion code
						String eobextvm1 = rseteob.getString("extension_valueMoney_value1").trim(); //no method found clm_oprtnl_dsprprtnt_amt
						String eobextvm2 = rseteob.getString("extension_valueMoney_value2").trim();//no method found clm_oprtnl_ime_amt
						String eobextvm3 = rseteob.getString("extension_valueMoney_value3").trim();//no method found clm_hipps_uncompd_care_amt


						String billextvc2 = rseteob.getString("Eob_billablePeriod_extension_valueCoding_code2").trim();//added CLM_QUERY_CD
						String Eobtpcd1 = rseteob.getString("clm_op_srvc_type_cd").trim();// Eob.type.coding[N].code
						String EobctIdent = rseteob.getString("Eob_contained_identifier_value").trim();//prvdr_oscar_num //Eob.contained.identifier[N].value
						String EobctNident = rseteob.getString("Eob_contained_identifier_value2").trim();//FAC_PRVDR_NPI_NUM //Eob.contained[N].identifier[N].value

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
						String c1billfac = rseteob.getString("c1billfac");//clm_bill_clsfctn_cd extension code
						 c3clm_prcdr_cd = rseteob.getString("c3clm_prcdr_cd");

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
								org.hl7.fhir.r4.model.Coding modcoding2 = new org.hl7.fhir.r4.model.Coding();
								org.hl7.fhir.r4.model.Coding modcoding3 = new org.hl7.fhir.r4.model.Coding();
								org.hl7.fhir.r4.model.Coding modcoding4 = new org.hl7.fhir.r4.model.Coding();
						org.hl7.fhir.r4.model.Coding pscoding = new org.hl7.fhir.r4.model.Coding();
						org.hl7.fhir.r4.model.Coding eobtpcoding = new org.hl7.fhir.r4.model.Coding();
								org.hl7.fhir.r4.model.Coding eobtpcoding2 = new org.hl7.fhir.r4.model.Coding();
						CareTeamComponent ctc = new CareTeamComponent();
						CareTeamComponent ctc2 = new CareTeamComponent();
						CareTeamComponent ctc3 = new CareTeamComponent();

						pscoding.setCode(eobipscc);
						pscoding.setDisplay("Product or Service_code");
						pscode.addCoding(pscoding);
						org.hl7.fhir.r4.model.Coding revcoding = new org.hl7.fhir.r4.model.Coding();
						revcoding.setCode(eobircc);
						revcoding.setDisplay("Eob_item_revenue_code");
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
								org.hl7.fhir.r4.model.Resource eobconres = new org.hl7.fhir.r4.model.Location();
								org.hl7.fhir.r4.model.Resource eobconres2 = new org.hl7.fhir.r4.model.Location();
								List <org.hl7.fhir.r4.model.Resource> eobconresL= new ArrayList<org.hl7.fhir.r4.model.Resource>();

							//	clinicid=apiCall.ApiGetid(EobctIdent, "Location");
							//	eobconres.setId("Location/"+clinicid);
							eobconres.setId(EobctIdent);
							eobconres2.setId(EobctNident);
							//EobctNident
								eobconresL.add(eobconres);
								eobconresL.add(eobconres2);

					//	eob.addContained(eobconres);
						eob.setContained(eobconresL);

						org.hl7.fhir.r4.model.Quantity itemquantity = new org.hl7.fhir.r4.model.Quantity();
						itemquantity.setValue(Double.parseDouble(eobiqv));

						modcoding.setCode(eobimcc1);
								modcoding.setDisplay("Eob_item_modifier_code1");
						modlist.add(modcoding);
						modcoding2.setCode(eobimcc2);
								modcoding2.setDisplay("Eob_item_modifier_code2");
						modlist.add(modcoding2);
						modcoding3.setCode(eobimcc3);
								modcoding3.setDisplay("Eob_item_modifier_code3");
						modlist.add(modcoding3);
						modcode.setCoding(modlist);
						item.addModifier(modcode);
						item.setQuantity(itemquantity);
						item.setRevenue(revcode);
						item.setProductOrService(pscode);
						org.hl7.fhir.r4.model.Reference pracreference2 = new org.hl7.fhir.r4.model.Reference();

						org.hl7.fhir.r4.model.Reference claimRef = new org.hl7.fhir.r4.model.Reference();

								org.hl7.fhir.r4.model.Extension c4exd = new org.hl7.fhir.r4.model.Extension();

						//c3clm_prcdr_cd
						//clmpseqnum
						eobprcc.setSequence(Integer.parseInt(clmpseqnum));
						eobprcc.setDate(prcdrdt);

						BenefitBalanceComponent bbc = new BenefitBalanceComponent();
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
						org.hl7.fhir.r4.model.Extension eobext2 = new org.hl7.fhir.r4.model.Extension();
								org.hl7.fhir.r4.model.Extension eobextval1 = new org.hl7.fhir.r4.model.Extension();
								org.hl7.fhir.r4.model.Extension eobextval2 = new org.hl7.fhir.r4.model.Extension();
								org.hl7.fhir.r4.model.Extension eobextval3 = new org.hl7.fhir.r4.model.Extension();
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
                       //eobext no place found for setting valuemoney
						eobexttp1.setId(c1billfac);//clm_bill_clsfctn_cd extension code
							//	eobexttp1.setUserData("Claim Bill Classification Code",c1billfac);
						eobext.setValue(eobexttp1);//clm_bill_clsfctn_cd extension code
						eobext.setId("Claim Bill Classification Code");
						eobextl.add(eobext);

						eobexttp2.setId(c1ext2);//clm_mdcr_npmt_rsn_cd eob extesnion code
						eobext2.setValue(eobexttp2);//clm_mdcr_npmt_rsn_cd eob extesnion code
						eobext2.setId("Claim_Medicare_Non-Payment_Reason_Code"); //clm_mdcr_npmt_rsn_cd eob extesnion code
						eobextl.add(eobext2);
								Type eobextvalmon1 = new org.hl7.fhir.r4.model.Money();
								Type eobextvalmon2 = new org.hl7.fhir.r4.model.Money();
								Type eobextvalmon3 = new org.hl7.fhir.r4.model.Money();
								Type eobextvalmon4 = new org.hl7.fhir.r4.model.Money();
								eobextvalmon1.setId(eobextvm1);//
								eobextval1.setValue(eobextvalmon1);
								eobextval1.setId("Claim Operational Indirect Medical Education Amount");
								eobextl.add(eobextval1);

								eobextvalmon2.setId(eobextvm2);//Claim Capital Disproportionate Amount
								eobextval2.setValue(eobextvalmon2);
								eobextval2.setId("Claim Capital Disproportionate Amount");
								eobextl.add(eobextval2);
								eobextvalmon3.setId(eobextvm3);
								eobextval3.setValue(eobextvalmon3);
								eobextval3.setId("Claim Operational disproportionate Amount");
								eobextl.add(eobextval3);

						eob.setExtension(eobextl);

						eobtpcoding.setCode(Eobtpcd1);//clm_op_srvc_type_cd Eob.type.coding[N].code
						eobtpcoding.setDisplay("Outpatient Service Type Code");
						eobtpl.add(eobtpcoding);
						eobtpcoding2.setCode(Eobtpcd2);//c1clm_type_cd Eob.type.coding[N].code
						eobtpcoding.setDisplay("Claim Type Code");
						eobtpl.add(eobtpcoding2);

						etcco.setCoding(eobtpl);
						pracreference2.setDisplay(pname);
						pracreference2.setReference("Practitioner/" + pracid);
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
						coding.setDisplay("Diagnosis Code");

						c4exd.setValue(extpcode);
						diagnosis.addExtension(c4exd);
						Type prcode1 = new org.hl7.fhir.r4.model.CodeableConcept();
						Type adcode1 = new org.hl7.fhir.r4.model.CodeableConcept();
						Type dccode2 = new org.hl7.fhir.r4.model.CodeableConcept();
						Type dccode3 = new org.hl7.fhir.r4.model.CodeableConcept();
						Type dccode4 = new org.hl7.fhir.r4.model.CodeableConcept();
						org.hl7.fhir.r4.model.CodeableConcept diagtype = new org.hl7.fhir.r4.model.CodeableConcept();

						prcode1.setId(c1prnpdiag.trim());
						prdiagnosis.setDiagnosis(prcode1);
						adcode1.setId(c1admtdiag.trim());
						addiagnosis.setDiagnosis(adcode1);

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
						org.hl7.fhir.r4.model.Coding sicoding5 = new org.hl7.fhir.r4.model.Coding();
						org.hl7.fhir.r4.model.Coding sicoding6 = new org.hl7.fhir.r4.model.Coding();
						org.hl7.fhir.r4.model.Coding sicoding7 = new org.hl7.fhir.r4.model.Coding();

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
						sicoding5.setCode(eobSIcode5);
						sicoding5.setDisplay("Beneficiary_Patient_Status_Code");
						sicl.add(sicoding5);
						sicoding6.setCode(eobSIcode6);
						sicoding6.setDisplay("Claim Bill Frequency Code");
						sicl.add(sicoding6);

						siccc.setCoding(sicl);
						sic.setCode(siccc);//System and code pertaining to the specific information

						org.hl7.fhir.r4.model.DateType siTiming = new org.hl7.fhir.r4.model.DateType();//assumption
								Date siTimedate = new SimpleDateFormat("yyyy-mm-dd").parse(eobSItiming);
                                siTiming.setValue(siTimedate);

						sic.setTiming(siTiming);
						//sic.setTiming()

//						billvc.setId(billextvc);
//						billext.setValue(billvc);
//						billextL.add(billext);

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
						claimRef.setDisplay(claimIdent);

						eob.setClaim(claimRef);
								insurC.setCoverage(covref);

						patientReference2.setReference("Patient/" + patid.trim());
						patientReference2.setDisplay(patname);
						//clm_prcdr_cd

						ItemsL.add(item);
						eob.setItem(ItemsL);
								providerreference2.setReference("Practitioner/" + pracid.trim());
								providerreference2.setDisplay(pname);
						eob.setPatient(patientReference2);
								eob.setProvider(providerreference2);

						eob.setCareTeam(ctclist);
						String eobStatus = rseteob.getString("eob_status").trim();
						if (eobStatus.equals("0")) {
							eob.setStatus(ExplanationOfBenefitStatus.ACTIVE);
						} else if (eobStatus.equals("1")) {
							eob.setStatus(ExplanationOfBenefitStatus.CANCELLED);
						} else if (eobStatus.equals("2")) {
							eob.setStatus(ExplanationOfBenefitStatus.DRAFT);
						}
							} catch (Exception ex) {
								ex.printStackTrace();
								Date date = new Date();
								String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(Calendar.getInstance().getTime());

								sql = "insert into batch_log values ('" + timeStamp + "','eob','" + ex.toString() + "','" + cliniccount + "','" + praccount + "','" + patcount + "','" + claimcount + "','" + eobcount + "',false)";
								System.out.println("The EOB error SQL is: " + sql + "");
								Connection conntop18 = DriverManager.getConnection("jdbc:postgresql://44.203.188.74:5432/dataqhealth", "postgres", "Dataqhealth1");
								Statement stmt8 = conntop18.createStatement();
								stmt8.executeQuery(sql);
							}

						} //end of eob while loop and incrementer



						prccoding.setCode(c3clm_prcdr_cd);
						prccoding.setDisplay("Procedure Code");
						eobprccd.addCoding(prccoding);

						if (eobprctpL.contains(eobprccd))
						{
						}
						else {
							eobprctpL.add(eobprccd);
						}
						eobprcc.setType(eobprctpL);
						if (pcL.contains(eobprcc))
						{
						}
						else {
							pcL.add(eobprcc);
						}

						eob.setProcedure(pcL);

						if(eobcodingtpL.contains(coding))
						{}
						else
						{
							eobcodingtpL.add(coding);
						}
						prccd.setCoding(eobcodingtpL);//c4prod_type Eob.diagnosis[N].type.coding.code
						if(diagtpL.contains(prccd))
						{}
						else
						{
							diagtpL.add(prccd);
						}
						diagnosis.setType(diagtpL);//c4prod_type Eob.diagnosis[N].type.coding.code
						ldc.add(prdiagnosis);
						ldc.add(diagnosis);
						ldc.add(addiagnosis);
						eob.setDiagnosis(ldc);
						eob.addIdentifier().setValue(claimIdent);
						eob.addSupportingInfo(sic);
						eob.addInsurance(insurC);
						eob.addTotal(totAmtCmp);
						eob.setType(etcco); // CLM_TYPE_CD from cclf1
						eob.setMeta(clmeta);

						FhirApiReq geteobidCall = new FhirApiReq();
						boolean testeobident =false;
						 testeobident = geteobidCall.ApiGet(claimIdent, "ExplanationOfBenefit");
						if (testeobident == false) {

							serOrg = jsonparser.encodeResourceToString(eob);
							System.out.println(serOrg);

							//	ApiPost(serOrg, "ExplanationOfBenefit");
							FhirApiReq far = new FhirApiReq();
							far.ApiPost(serOrg, "ExplanationOfBenefit");
						}

				//end of while nested eob loop
											} catch (Exception ex) {
												ex.printStackTrace();
												Date date = new Date();
												String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(Calendar.getInstance().getTime());
												sql = "insert into batch_log values ('" + timeStamp + "','eob','" + ex.toString() + "','" + cliniccount + "','" + praccount + "','" + patcount + "','" + claimcount + "','" + eobcount + "',false)";
												System.out.println("The EOB error SQL is: " + sql + "");
												Connection conntop18 = DriverManager.getConnection("jdbc:postgresql://44.203.188.74:5432/dataqhealth", "postgres", "Dataqhealth1");
												Statement stmt8 = conntop18.createStatement();
												stmt8.executeQuery(sql);
											}
										}//end of if condition for calim if it alrady exists
									}//end of while nested claim loop
								} catch (Exception ex) {
									ex.printStackTrace();
									Date date = new Date();
									String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(Calendar.getInstance().getTime());
									sql = "insert into batch_log values ('" + timeStamp + "','Claim','" + ex.toString() + "','" + cliniccount + "','" + praccount + "','" + patcount + "','" + claimcount + "','" + eobcount + "',false)";
									System.out.println("The claim error SQL is: " + sql + "");
									Connection conntop5 = DriverManager.getConnection("jdbc:postgresql://44.203.188.74:5432/dataqhealth", "postgres", "Dataqhealth1");
									Statement stmt9 = conntop5.createStatement();
									stmt9.executeQuery(sql);
								}//end of try cathc for nested clain

						}//end of pat resultset loop
					} catch (Exception ex) {
						ex.printStackTrace();
						Date date = new Date();
						String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(Calendar.getInstance().getTime());

						sql = "insert into batch_log values ('" + timeStamp + "','Patient','" + ex.toString() + "','" + cliniccount + "','" + praccount + "','" + patcount + "','" + claimcount + "','" + eobcount + "',false)";
						System.out.println("The Patient error SQL is: " + sql + "");
						Connection conntop4 = DriverManager.getConnection("jdbc:postgresql://44.203.188.74:5432/dataqhealth", "postgres", "Dataqhealth1");
						Statement stmt10 = conntop4.createStatement();
						stmt10.executeQuery(sql);
					}


				}//end of prac resultset loop
			} catch (Exception ex) {
				ex.printStackTrace();
				Date date = new Date();
				String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(Calendar.getInstance().getTime());
				sql = "insert into batch_log values ('" + timeStamp + "','Practitioner','" + ex.toString() + "','" + cliniccount + "','" + praccount + "','" + patcount + "','" + claimcount + "','" + eobcount + "',false)";
				System.out.println("The Practitioner error SQL is: " + sql + "");
				Connection conntop3 = DriverManager.getConnection("jdbc:postgresql://44.203.188.74:5432/dataqhealth", "postgres", "Dataqhealth1");
				Statement stmt11 = conntop3.createStatement();
				stmt11.executeQuery(sql);
			}//	}//end of practitioner loop
			//cliniccount++;
		}//end of clinic resultset loop

		} catch (Exception ex) {
			ex.printStackTrace();
			Date date = new Date();
			String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(Calendar.getInstance().getTime());
			sql = "insert into batch_log values ('"+timeStamp+"','Clinic','"+ex.toString()+"','"+cliniccount+"','"+praccount+"','"+patcount+"','"+claimcount+"','"+eobcount+"',false)";
			System.out.println("The clinic error SQL is: " + sql + "");
			Connection conntop3 = DriverManager.getConnection("jdbc:postgresql://44.203.188.74:5432/dataqhealth","postgres", "Dataqhealth1");
			Statement stmt12 = conntop3.createStatement();
			stmt12.executeQuery(sql);
		}
		}//end of clinic loop


	}//end of organization resultset while loop
	rowCount=cliniccount;

			//}//commenting on the 12th of april 2022
			//end of acolist for loop
			// start of nested loop structure for practioner and patient

			System.out.println("Total number of records = " + rowCount);
			Date date = new Date();
			String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(Calendar.getInstance().getTime());
			String sql43 = "insert into batch_log values ('"+timeStamp+"','Organization','--','"+cliniccount+"','"+praccount+"','"+patcount+"','"+claimcount+"','"+eobcount+"',true)";
			System.out.println("The final count SQL is: " + sql43 + "");
			Connection conntop2 = DriverManager.getConnection(
					"jdbc:postgresql://44.203.188.74:5432/dataqhealth",
					"postgres", "Dataqhealth1");
			Statement stmt13 = conntop2.createStatement();
			stmt13.executeQuery(sql43);
		}
		catch(SQLException | ClassNotFoundException ex) {
		ex.printStackTrace();
		Date date = new Date();
		String sql46 = "insert into batch_log values ('"+date.getTime()+"','Top Catch','"+ex.getMessage()+"','"+cliniccount+"','"+praccount+"','"+patcount+"','"+claimcount+"','"+eobcount+"',false)";
		System.out.println("The top error catch  SQL is: " + sql46 + "");
		try{Class.forName("org.postgresql.Driver");
		Connection conntop = DriverManager.getConnection(
				"jdbc:postgresql://44.203.188.74:5432/dataqhealth",
	"postgres", "Dataqhealth1");
		Statement stmt14 = conntop.createStatement();
		stmt14.executeQuery(sql46);
			}
			catch(Exception e2){e2.printStackTrace();}

		}  // Step

		//com.example.mdbspringboot.model.ContactPoint tobj1 = new com.example.mdbspringboot.model.ContactPoint();
//		org.hl7.fhir.r5.model.ContactPoint cp = new org.hl7.fhir.r5.model.ContactPoint();
//		org.hl7.fhir.r5.model.ContactPoint.ContactPointUse cpu = HOME;
//		org.hl7.fhir.r5.model.ContactPoint.ContactPointSystem cps =  PHONE;
//		cp.setRank(1);
//		cp.setSystem(cps);
//		cp.setValue("(0330)- 789-8967");
//		cp.setUse(cpu);
////		tobj1.setUse("mobile");
////		tobj1.setRank("1");
////		tobj1.setSystem("phone");
////		tobj1.setValue("(0330)- 789-8967");
//		Coding t = new Coding();
//		t.setCode("M");
//		CodeableConcept cc = new CodeableConcept();
//		cc.addCoding(t);
//		Date bdate = new Date();
//		Date pdate = new Date();
//		try {
//			bdate = new SimpleDateFormat("dd/MM/yyyy").parse("1944-11-17");
//		}catch(Exception ex){ }
//
//
//		Patient.PatientCommunicationComponent pcc = new Patient.PatientCommunicationComponent();
//		t.setCode("en");
//		t.setDisplay("English");
//	    cc.addCoding(t);
//	    pcc.setLanguage(cc);
//		pcc.setPreferred(true);
//		DataType dataType = new BooleanType() ;
//		dataType.setUserData("DeaceaseBoolean",false);
//		Enumerations.AdministrativeGender agender = Enumerations.AdministrativeGender.FEMALE;
//		Address fhiraddress = new Address();
//		fhiraddress.setCity("Karachi");
//		fhiraddress.setCountry("");
//		fhiraddress.setUse(Address.AddressUse.HOME);
//		fhiraddress.setPostalCode("775500");
//		StringType st = new StringType();
//		st.setValue("Address Line 1");
//		fhiraddress.setLine(Arrays.asList(st));
//		fhiraddress.setState("Sindh");
//		fhiraddress.setType(Address.AddressType.POSTAL);
//		HumanName hname = new HumanName();
//		Period period = new Period();
//
//		try {
//			pdate = new SimpleDateFormat("dd/MM/yyyy").parse("2018-11-17");
//		}catch(Exception ex){ }
//		period.setStart(pdate);
//		try {
//			pdate = new SimpleDateFormat("dd/MM/yyyy").parse("2023-11-17");
//		}catch(Exception ex){ }
//
//		period.setEnd(pdate);
//
//		hname.setFamily("Khandahari");
//		hname.setUse(HumanName.NameUse.OFFICIAL);
//		st.setValue("Richard");
//		hname.setGiven(Arrays.asList(st));
//		hname.setPeriod(period);
//		st.setValue("Mr.");
//		hname.setSuffix(Arrays.asList(st));
//		t.setCode("C");
//		cc.addCoding(t);
//
//		Patient.ContactComponent ccpt = new Patient.ContactComponent();
//		ccpt.setGender(agender);
//		ccpt.setAddress(fhiraddress);
//		ccpt.setTelecom(Arrays.asList(cp));
//		ccpt.setName(hname);
//		ccpt.setRelationship(Arrays.asList(cc));
//		ccpt.setPeriod(period);
//
//		patient.setId("pFhir907");
//		List<Identifier> theIdentifier = new ArrayList<Identifier>();
//		Identifier ident = new Identifier();
//		ident.setId("pFhir907");
//		theIdentifier.add(ident);
//		//patient.setIdentifier(theIdentifier );
//		patient.setIdentifier(Arrays.asList(ident));
//
//	//	patient.addIdentifier().setSystem("http://optum.com/MRNs").setValue("007");
//
//		patient.addName().setFamily("Chakravarty").addGiven("Mithun").addGiven("A");
//
//		patient.addAddress().addLine("Address Line 1");
//
//		patient.addAddress().setCity("Mumbai");
//
//		patient.addAddress().setCountry("India");
//		patient.setTelecom(Arrays.asList(cp));
//		patient.setMaritalStatus(cc);
//
//		patient.setBirthDate(bdate);
//		patient.setActive(true);
//
//		patient.setGender(agender);
//		//patient.setDeceased()
//		patient.setCommunication(Arrays.asList(pcc));
//		patient.setDeceased(dataType);
//		patient.setContact(Arrays.asList(ccpt));
//
//		patientRepository.save(patient);

	}

	class DeceasedType extends Type {

		@Override
		protected Type typedCopy() {
			return null;
		}
		//public Enumerations isDeceased{}
	}
	public String ApiPost(String serOrg,String ResourceType )
	{
		String result ="1";
		try{
			HttpClient httpClient    = HttpClientBuilder.create().build();
			HttpPost postreq = new HttpPost("http://fhir.dataqhealth.com/fhir/"+ResourceType);
			StringEntity postingString = new StringEntity(serOrg, ContentType.APPLICATION_JSON);
			postreq.setEntity(postingString);
			HttpResponse response = httpClient.execute(postreq);
			InputStream is = response.getEntity().getContent();
			Reader reader = new InputStreamReader(is);
			BufferedReader bufferedReader = new BufferedReader(reader);
			StringBuilder builder = new StringBuilder();
			while (true) {
				try {
					String line = bufferedReader.readLine();
					if (line != null) {
						builder.append(line);
					} else {
						break;
					}
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
			String tempbuilder= builder.toString();
			System.out.println("success after api request: "+tempbuilder);
			JSONObject myResponse =  new JSONObject(tempbuilder.substring(tempbuilder.indexOf("{"), tempbuilder.lastIndexOf("}") + 1));
			result=myResponse.getString("id");
		}
		catch (ClientProtocolException | JSONException e) {
			e.printStackTrace();
		} catch (IOException e) {
			e.printStackTrace();
		}
		return result;
	}


//	public void run(String... args) {
//
//		//system": "phone",
//		//      "value": "(03) 3410 5613",
//		//      "use": "mobile",
//		//      "rank": 2
//		TelecomList tobj1 = new TelecomList();
//		tobj1.setUse("mobile");
//		tobj1.setRank("1");
//		tobj1.setSystem("phone");
//		tobj1.setValue("(0330)- 789-8967");
//
//		//tlist.setTel1(tobj1);
//        //newlist.set(tobj1);
//
//		List nline = new ArrayList();
//		nline.add("115 oswald drive");
//		nline.add("brooklyn");
//		nline.add("NewWark");
//		nline.add("NewYork");
//
//		List list = new ArrayList();
//
//		Name mname = new Name();
//		mname.setText("Mrs Falzanah Siddiqui");
//		mname.setFamily("Siddiqui");
//		mname.setUse("official");
//		mname.setGiven(Arrays.asList("Falzanah"));
//		mname.setPrefix(Arrays.asList("") );
//		mname.setSuffix(Arrays.asList(""));
//		Name cname = new Name();
//		cname.setText("Baby Ahmed");
//		cname.setFamily("Siddiqui");
//		cname.setUse("official");
//		cname.setGiven(Arrays.asList("Ahmed"));
//		cname.setPrefix(Arrays.asList("") );
//		cname.setSuffix(Arrays.asList(""));
//
//        //List<String> list = Arrays.asList("foo", "bar");
//
//		Address addr = new Address();
//		addr.setCity("Newwark");
//		addr.setDistrict("NewWark");
//		addr.setState("NewYork");
//		addr.setLine(nline);
//        Link link = new Link();
//		link.setPatientname("Mrs Siddiqui");
//        link.setPatientcode("MB-82");
//
//        //link.setPatientName("Mrs Siddiqui");
//		// link.setPatientName("Baby Ahmed");
//
//		Patient patient = new Patient();
//		Practitioner practitioner = new Practitioner();
//		Encounter encounter = new Encounter();
//		//patient.setId("AL587");
//		patient.setPid("p404"); // unique id with @ID must be different
//		patient.setResourceType("Patient");
//		patient.setActive(true);
//		patient.setName(Arrays.asList(cname));
//		//patient.setPatientName("Mrs Falzanah Siddiqui");
//		//patient.setPatientName("Adam Gonzalez");
//		//patient.setPatientName("Baby Ahmed");
//		patient.setGender(Gender.Male);
//		patient.setTelecom(Arrays.asList(tobj1));
//		patient.setAddress(Arrays.asList(addr));
//        patient.setLink(link);
//		patient.setLinkcode(304);
//		Name dname = new Name();
//		dname.setText("Dokter Bronsig");
//		dname.setFamily("Bronsig");
//		dname.setUse("official");
//		dname.setGiven(Arrays.asList("Arend"));
//		dname.setPrefix(Arrays.asList("PDEng.") );
//		dname.setSuffix(Arrays.asList("Drs."));
//
//		TelecomList tobj2 = new TelecomList();
//		tobj2.setUse("mobile");
//		tobj2.setRank("1");
//		tobj2.setSystem("office");
//		tobj2.setValue("(563)-897-9876");
//		//tlist.setTel1(tobj2);
//		practitioner.setResourceType("Practitioner");
//		practitioner.setAddress(Arrays.asList(addr));
//		practitioner.setPracid("f201");
//		practitioner.setTelecom(Arrays.asList(tobj2));
//		practitioner.setActive(true);
//		practitioner.setName(Arrays.asList(dname));
//		practitioner.setGender(Gender.Male);
//
//		Individual ind = new Individual();
//		ind.setEntity(EntityType.Practitioner);
//		ind.setPractitionerId("f201");
//		Participant participant = new Participant();
//
//		participant.setIndividual(ind);
//		Subject subject = new Subject();
//		subject.setDisplay(mname.getText());
//		subject.setPatientid("p404");
//		subject.setReference(EntityType.Patient);
//
//		encounter.setResourceType("Encounter");
//        encounter.setEid("e201");
//		encounter.setParticipant(Arrays.asList(participant));
//        encounter.setSubject(subject);
//
////		patientRepository.save(patient);
////		System.out.println("-------------CREATE Patient-------------------------------\n");
////		practitionerRepository.save(practitioner);
////		System.out.println("-------------CREATE Practitioner-------------------------------\n");
////		encounterRepository.save(encounter);
////		System.out.println("-------------CREATE Encounter-------------------------------\n");
////	/////////////////

//	}



//		// Clean up any previous data
//		groceryItemRepo.deleteAll(); // Doesn't delete the collection
//
//		System.out.println("-------------CREATE GROCERY ITEMS-------------------------------\n");
//
//		createGroceryItems();
//
//		System.out.println("\n----------------SHOW ALL GROCERY ITEMS---------------------------\n");
//
//		showAllGroceryItems();
//
//		System.out.println("\n--------------GET ITEM BY NAME-----------------------------------\n");
//
//		getGroceryItemByName("Whole Wheat Biscuit");
//
//		System.out.println("\n-----------GET ITEMS BY CATEGORY---------------------------------\n");
//
//		getItemsByCategory("millets");
//
//		System.out.println("\n-----------UPDATE CATEGORY NAME OF ALL GROCERY ITEMS----------------\n");
//
//		updateCategoryName("snacks");
//
//		System.out.println("\n-----------UPDATE QUANTITY OF A GROCERY ITEM------------------------\n");
//
//		updateItemQuantity("Bonny Cheese Crackers Plain", 10);
//
//		System.out.println("\n----------DELETE A GROCERY ITEM----------------------------------\n");
//
//		deleteGroceryItem("Kodo Millet");
//
//		System.out.println("\n------------FINAL COUNT OF GROCERY ITEMS-------------------------\n");
//
//		findCountOfGroceryItems();
//
//		System.out.println("\n-------------------THANK YOU---------------------------");
//



	// CRUD operations

	//CREATE
//	void createGroceryItems() {
//		System.out.println("Data creation started...");
//
//		groceryItemRepo.save(new GroceryItem("Whole Wheat Biscuit", "Whole Wheat Biscuit", 5, "snacks"));
//		groceryItemRepo.save(new GroceryItem("Kodo Millet", "XYZ Kodo Millet healthy", 2, "millets"));
//		groceryItemRepo.save(new GroceryItem("Dried Red Chilli", "Dried Whole Red Chilli", 2, "spices"));
//		groceryItemRepo.save(new GroceryItem("Pearl Millet", "Healthy Pearl Millet", 1, "millets"));
//		groceryItemRepo.save(new GroceryItem("Cheese Crackers", "Bonny Cheese Crackers Plain", 6, "snacks"));
//
//		System.out.println("Data creation complete...");
//	}

	// READ
	// 1. Show all the data
//	 public void showAllGroceryItems() {
//
//		 itemList = groceryItemRepo.findAll();
//
//		 itemList.forEach(item -> System.out.println(getItemDetails(item)));
//	 }
//
//	 // 2. Get item by name
//	 public void getGroceryItemByName(String name) {
//		 System.out.println("Getting item by name: " + name);
//		 GroceryItem item = groceryItemRepo.findItemByName(name);
//		 System.out.println(getItemDetails(item));
//	 }
//
//	 // 3. Get name and items of a all items of a particular category
//	 public void getItemsByCategory(String category) {
//		 System.out.println("Getting items for the category " + category);
//		 List<GroceryItem> list = groceryItemRepo.findAll(category);
//
//		 list.forEach(item -> System.out.println("Name: " + item.getName() + ", Quantity: " + item.getItemQuantity()));
//	 }
//
//	 // 4. Get count of documents in the collection
//	 public void findCountOfGroceryItems() {
//		 long count = groceryItemRepo.count();
//		 System.out.println("Number of documents in the collection = " + count);
//	 }
//
//	 // UPDATE APPROACH 1: Using MongoRepository
//	 public void updateCategoryName(String category) {
//
//		 // Change to this new value
//		 String newCategory = "munchies";
//
//		 // Find all the items with the category
//		 List<GroceryItem> list = groceryItemRepo.findAll(category);
//
//		 list.forEach(item -> {
//			 // Update the category in each document
//			 item.setCategory(newCategory);
//		 });
//
//		 // Save all the items in database
//		 List<GroceryItem> itemsUpdated = groceryItemRepo.saveAll(list);
//
//		 if(itemsUpdated != null)
//			 System.out.println("Successfully updated " + itemsUpdated.size() + " items.");
//	 }
//
//
//	 // UPDATE APPROACH 2: Using MongoTemplate
//	 public void updateItemQuantity(String name, float newQuantity) {
//		 System.out.println("Updating quantity for " + name);
//		 customRepo.updateItemQuantity(name, newQuantity);
//	 }
//
//	 // DELETE
//	 public void deleteGroceryItem(String id) {
//		 groceryItemRepo.deleteById(id);
//		 System.out.println("Item with id " + id + " deleted...");
//	 }
//	 // Print details in readable form
//
//	 public String getItemDetails(GroceryItem item) {
//
//		 System.out.println(
//		 "Item Name: " + item.getName() +
//		 ", \nItem Quantity: " + item.getItemQuantity() +
//		 ", \nItem Category: " + item.getCategory()
//		 );
//
//		 return "";
//	 }
}

