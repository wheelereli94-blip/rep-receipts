package com.example.data

import com.example.data.model.StateCivicResources

/**
 * Official 50-state government civic directory providing verified .gov / official legislature links
 * for finding State Senators, State Representatives, Governors, and local election/voter portals.
 */
object StateCivicDirectory {

    private val resourcesByState: Map<String, StateCivicResources> = listOf(
        StateCivicResources("AL", "Alabama", "Alabama Legislature", "https://www.legislature.state.al.us/aliswww/default.aspx", "https://governor.alabama.gov/contact/", "https://www.sos.alabama.gov/alabama-votes"),
        StateCivicResources("AK", "Alaska", "Alaska State Legislature", "https://akleg.gov/index.php", "https://gov.alaska.gov/contact/", "https://www.elections.alaska.gov/"),
        StateCivicResources("AZ", "Arizona", "Arizona State Legislature", "https://www.azleg.gov/findmylegislator/", "https://azgovernor.gov/office-arizona-governor/form/contact-governor-hobbs", "https://my.arizona.vote/"),
        StateCivicResources("AR", "Arkansas", "Arkansas General Assembly", "https://www.arkleg.state.ar.us/Legislators/List", "https://governor.arkansas.gov/online-services/contact-us/", "https://www.sos.arkansas.gov/elections"),
        StateCivicResources("CA", "California", "California State Legislature", "https://findyourrep.legislature.ca.gov/", "https://www.gov.ca.gov/contact/", "https://www.sos.ca.gov/elections"),
        StateCivicResources("CO", "Colorado", "Colorado General Assembly", "https://leg.colorado.gov/find-my-legislator", "https://www.colorado.gov/governor/contact-us", "https://www.sos.state.co.us/pubs/elections/main.html"),
        StateCivicResources("CT", "Connecticut", "Connecticut General Assembly", "https://www.cga.ct.gov/asp/menu/cgafindleg.asp", "https://portal.ct.gov/governor/contact/email-governor-lamont", "https://portal.ct.gov/sots/election-services/voter-information/voter-fact-sheet"),
        StateCivicResources("DE", "Delaware", "Delaware General Assembly", "https://legis.delaware.gov/FindMyLegislator", "https://governor.delaware.gov/contact-us/", "https://elections.delaware.gov/"),
        StateCivicResources("FL", "Florida", "Florida Legislature", "https://www.myfloridahouse.gov/FindYourRepresentative", "https://www.flgov.com/email-the-governor/", "https://dos.fl.gov/elections/"),
        StateCivicResources("GA", "Georgia", "Georgia General Assembly", "https://www.legis.ga.gov/find-my-legislator", "https://gov.georgia.gov/contact-us", "https://mvp.sos.ga.gov/"),
        StateCivicResources("HI", "Hawaii", "Hawaii State Legislature", "https://www.capitol.hawaii.gov/fyl/", "https://governor.hawaii.gov/contact-us/", "https://elections.hawaii.gov/"),
        StateCivicResources("ID", "Idaho", "Idaho State Legislature", "https://legislature.idaho.gov/legislators/whosmylegislator/", "https://gov.idaho.gov/contact-us/", "https://voteidaho.gov/"),
        StateCivicResources("IL", "Illinois", "Illinois General Assembly", "https://www.elections.il.gov/ElectionOperations/DistrictLocator/AddressFinder.aspx", "https://gov.illinois.gov/contact-us.html", "https://www.elections.il.gov/"),
        StateCivicResources("IN", "Indiana", "Indiana General Assembly", "https://iga.in.gov/information/find-legislators", "https://www.in.gov/gov/contact-us/", "https://indianavoters.in.gov/"),
        StateCivicResources("IA", "Iowa", "Iowa General Assembly", "https://www.legis.iowa.gov/legislators/find", "https://governor.iowa.gov/contact-office-governor", "https://sos.iowa.gov/elections/voterinformation/"),
        StateCivicResources("KS", "Kansas", "Kansas Legislature", "https://www.kslegislature.gov/li/b2025_26/chamber/find_your_legislator/", "https://governor.kansas.gov/serving-kansans/office-of-the-governor/contact/", "https://sos.ks.gov/elections/elections.html"),
        StateCivicResources("KY", "Kentucky", "Kentucky General Assembly", "https://apps.legislature.ky.gov/findyourlegislator/findyourlegislator.html", "https://governor.ky.gov/contact/contact-us", "https://vrsws.sos.ky.gov/vic/"),
        StateCivicResources("LA", "Louisiana", "Louisiana State Legislature", "https://www.legis.la.gov/legis/FindMyLegislators.aspx", "https://gov.louisiana.gov/index.cfm/form/home/4", "https://voterportal.sos.la.gov/"),
        StateCivicResources("ME", "Maine", "Maine State Legislature", "https://legislature.maine.gov/house/house/MemberProfiles/FindMyLegislator", "https://www.maine.gov/governor/mills/contact", "https://www.maine.gov/sos/cec/elec/"),
        StateCivicResources("MD", "Maryland", "Maryland General Assembly", "https://mgaleg.maryland.gov/mgawebsite/Members/District", "https://governor.maryland.gov/contact-us/Pages/default.aspx", "https://elections.maryland.gov/"),
        StateCivicResources("MA", "Massachusetts", "Massachusetts General Court", "https://malegislature.gov/Search/FindMyLegislator", "https://www.mass.gov/info-details/email-the-governors-office", "https://www.sec.state.ma.us/divisions/elections/elections-and-voting.htm"),
        StateCivicResources("MI", "Michigan", "Michigan Legislature", "https://www.house.mi.gov/AllRepresentatives", "https://www.michigan.gov/whitmer/contact", "https://mvic.sos.state.mi.us/"),
        StateCivicResources("MN", "Minnesota", "Minnesota Legislature", "https://www.gis.lcc.mn.gov/iMaps/districts/", "https://mn.gov/governor/connect/contact-us/", "https://www.sos.state.mn.us/elections-voting/"),
        StateCivicResources("MS", "Mississippi", "Mississippi Legislature", "https://www.legislature.ms.gov/legislators/", "https://governorreeves.ms.gov/contact/", "https://www.sos.ms.gov/yall-vote"),
        StateCivicResources("MO", "Missouri", "Missouri General Assembly", "https://www.senate.mo.gov/LegisLookup/Default.aspx", "https://governor.mo.gov/contact-us", "https://www.sos.mo.gov/elections/goVoteMissouri"),
        StateCivicResources("MT", "Montana", "Montana State Legislature", "https://leg.mt.gov/map/", "https://gov.mt.gov/contact/", "https://votemt.gov/"),
        StateCivicResources("NE", "Nebraska", "Nebraska Unicameral Legislature", "https://nebraskalegislature.gov/senators/senator_find.php", "https://governor.nebraska.gov/contact-governor", "https://sos.nebraska.gov/elections/voter-information"),
        StateCivicResources("NV", "Nevada", "Nevada Legislature", "https://www.leg.state.nv.us/App/Legislator/A/api/", "https://gov.nv.gov/Contact/Contact/", "https://www.nvsos.gov/sos/elections"),
        StateCivicResources("NH", "New Hampshire", "New Hampshire General Court", "https://www.gencourt.state.nh.us/house/members/", "https://www.governor.nh.gov/contact-us", "https://app.sos.nh.gov/"),
        StateCivicResources("NJ", "New Jersey", "New Jersey Legislature", "https://www.njleg.state.nj.us/districts", "https://www.nj.gov/governor/contact/", "https://nj.gov/state/elections/vote.shtml"),
        StateCivicResources("NM", "New Mexico", "New Mexico Legislature", "https://www.nmlegis.gov/Members/Find_My_Legislator", "https://www.governor.state.nm.us/contact-the-governor/", "https://www.sos.nm.gov/voting-and-elections/"),
        StateCivicResources("NY", "New York", "New York State Legislature", "https://nyassembly.gov/mem/search/", "https://www.governor.ny.gov/content/governor-contact-form", "https://www.elections.ny.gov/"),
        StateCivicResources("NC", "North Carolina", "North Carolina General Assembly", "https://www.ncleg.gov/FindYourLegislators", "https://governor.nc.gov/contact/contact-governor", "https://www.ncsbe.gov/"),
        StateCivicResources("ND", "North Dakota", "North Dakota Legislative Assembly", "https://ndlegis.gov/districts", "https://www.governor.nd.gov/contact", "https://vip.sos.nd.gov/"),
        StateCivicResources("OH", "Ohio", "Ohio General Assembly", "https://www.legislature.ohio.gov/members/district-maps", "https://governor.ohio.gov/contact", "https://www.ohiosos.gov/elections/"),
        StateCivicResources("OK", "Oklahoma", "Oklahoma State Legislature", "https://www.oklegislature.gov/FindMyLegislature.aspx", "https://oklahoma.gov/governor/contact.html", "https://oklahoma.gov/elections.html"),
        StateCivicResources("OR", "Oregon", "Oregon Legislative Assembly", "https://geo.maps.arcgis.com/apps/instant/lookup/index.html?appid=fd070b56c975456ea2a25f7e3f4289d1", "https://www.oregon.gov/gov/pages/contact-us.aspx", "https://sos.oregon.gov/voting/Pages/default.aspx"),
        StateCivicResources("PA", "Pennsylvania", "Pennsylvania General Assembly", "https://www.legis.state.pa.us/cfdocs/legis/home/findyourlegislator/", "https://www.pa.gov/agencies/governor/contact.html", "https://www.vote.pa.gov/"),
        StateCivicResources("RI", "Rhode Island", "Rhode Island General Assembly", "https://vote.sos.ri.gov/Home/PollingPlaces?ActiveFlag=3", "https://governor.ri.gov/contact", "https://vote.sos.ri.gov/"),
        StateCivicResources("SC", "South Carolina", "South Carolina General Assembly", "https://www.scstatehouse.gov/legislatorssearch.php", "https://governor.sc.gov/contact-governors-office", "https://scvotes.gov/"),
        StateCivicResources("SD", "South Dakota", "South Dakota Legislature", "https://sdlegislature.gov/Legislators/Find", "https://governor.sd.gov/office/contact.aspx", "https://sdsos.gov/elections-voting/"),
        StateCivicResources("TN", "Tennessee", "Tennessee General Assembly", "https://wapp.capitol.tn.gov/Apps/fml2022/search.aspx", "https://www.tn.gov/governor/contact-us.html", "https://sos.tn.gov/elections"),
        StateCivicResources("TX", "Texas", "Texas Legislature", "https://wrm.capitol.texas.gov/home", "https://gov.texas.gov/contact", "https://www.votetexas.gov/"),
        StateCivicResources("UT", "Utah", "Utah State Legislature", "https://le.utah.gov/GIS/findDistrict.jsp", "https://governor.utah.gov/contact/", "https://vote.utah.gov/"),
        StateCivicResources("VT", "Vermont", "Vermont General Assembly", "https://legislature.vermont.gov/people/", "https://governor.vermont.gov/contact-us", "https://sos.vermont.gov/elections/"),
        StateCivicResources("VA", "Virginia", "Virginia General Assembly", "https://whosmy.virginiageneralassembly.gov/", "https://www.governor.virginia.gov/communicating-with-the-governors-office/", "https://www.elections.virginia.gov/"),
        StateCivicResources("WA", "Washington", "Washington State Legislature", "https://app.leg.wa.gov/DistrictFinder/", "https://governor.wa.gov/contacting-governor", "https://www.sos.wa.gov/elections"),
        StateCivicResources("WV", "West Virginia", "West Virginia Legislature", "https://www.wvlegislature.gov/Districts/maps.cfm", "https://governor.wv.gov/Pages/SubmitaCommenttotheGovernor.aspx", "https://sos.wv.gov/elections/Pages/default.aspx"),
        StateCivicResources("WI", "Wisconsin", "Wisconsin State Legislature", "https://maps.legis.wisconsin.gov/", "https://evers.wi.gov/Pages/Home.aspx", "https://myvote.wi.gov/"),
        StateCivicResources("WY", "Wyoming", "Wyoming Legislature", "https://www.wyoleg.gov/Legislators", "https://governor.wyo.gov/contact", "https://sos.wyo.gov/Elections/Default.aspx")
    ).associateBy { it.stateCode }

    fun findForState(stateCode: String): StateCivicResources? =
        resourcesByState[stateCode.uppercase()]
}
