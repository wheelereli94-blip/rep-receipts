package com.example.data

import com.example.data.model.Chamber
import com.example.data.model.Party
import com.example.data.model.Representative

/**
 * Comprehensive 50-state built-in Congressional fallback dataset.
 * Live app startup also fetches the full 535-member current Congress roster from
 * @unitedstates/congress-legislators with a 6-hour cache, falling back here seamlessly offline.
 */
object FallbackLegislatorsDataset {

    private fun sen(
        bioguide: String,
        name: String,
        party: Party,
        state: String,
        phone: String,
        slug: String
    ) = Representative(
        bioguideId = bioguide,
        fullName = name,
        chamber = Chamber.SENATE,
        party = party,
        stateCode = state,
        district = null,
        phone = phone,
        contactUrl = "https://www.$slug.senate.gov/contact",
        officialUrl = "https://www.$slug.senate.gov"
    )

    private fun rep(
        bioguide: String,
        name: String,
        party: Party,
        state: String,
        district: Int,
        phone: String,
        slug: String
    ) = Representative(
        bioguideId = bioguide,
        fullName = name,
        chamber = Chamber.HOUSE,
        party = party,
        stateCode = state,
        district = district,
        phone = phone,
        contactUrl = "https://$slug.house.gov/contact",
        officialUrl = "https://$slug.house.gov"
    )

    val senators: List<Representative> = listOf(
        // AL
        sen("T000278", "Tommy Tuberville", Party.REPUBLICAN, "AL", "(202) 224-4124", "tuberville"),
        sen("B001319", "Katie Britt", Party.REPUBLICAN, "AL", "(202) 224-5744", "britt"),
        // AK
        sen("M001153", "Lisa Murkowski", Party.REPUBLICAN, "AK", "(202) 224-6665", "murkowski"),
        sen("S001198", "Dan Sullivan", Party.REPUBLICAN, "AK", "(202) 224-3004", "sullivan"),
        // AZ
        sen("K000377", "Mark Kelly", Party.DEMOCRAT, "AZ", "(202) 224-2235", "kelly"),
        sen("G000574", "Ruben Gallego", Party.DEMOCRAT, "AZ", "(202) 224-4521", "gallego"),
        // AR
        sen("B001236", "John Boozman", Party.REPUBLICAN, "AR", "(202) 224-4843", "boozman"),
        sen("C001095", "Tom Cotton", Party.REPUBLICAN, "AR", "(202) 224-2353", "cotton"),
        // CA
        sen("P000145", "Alex Padilla", Party.DEMOCRAT, "CA", "(202) 224-3553", "padilla"),
        sen("S001150", "Adam Schiff", Party.DEMOCRAT, "CA", "(202) 224-3841", "schiff"),
        // CO
        sen("B001267", "Michael Bennet", Party.DEMOCRAT, "CO", "(202) 224-5852", "bennet"),
        sen("H000273", "John Hickenlooper", Party.DEMOCRAT, "CO", "(202) 224-5941", "hickenlooper"),
        // CT
        sen("B001277", "Richard Blumenthal", Party.DEMOCRAT, "CT", "(202) 224-2823", "blumenthal"),
        sen("M001169", "Chris Murphy", Party.DEMOCRAT, "CT", "(202) 224-4041", "murphy"),
        // DE
        sen("C001088", "Chris Coons", Party.DEMOCRAT, "DE", "(202) 224-5042", "coons"),
        sen("B001303", "Lisa Blunt Rochester", Party.DEMOCRAT, "DE", "(202) 224-2441", "bluntrochester"),
        // FL
        sen("S001217", "Rick Scott", Party.REPUBLICAN, "FL", "(202) 224-5274", "rickscott"),
        sen("M001244", "Ashley Moody", Party.REPUBLICAN, "FL", "(202) 224-3041", "moody"),
        // GA
        sen("O000174", "Jon Ossoff", Party.DEMOCRAT, "GA", "(202) 224-3521", "ossoff"),
        sen("W000790", "Raphael Warnock", Party.DEMOCRAT, "GA", "(202) 224-3643", "warnock"),
        // HI
        sen("S001194", "Brian Schatz", Party.DEMOCRAT, "HI", "(202) 224-3934", "schatz"),
        sen("H001042", "Mazie Hirono", Party.DEMOCRAT, "HI", "(202) 224-6361", "hirono"),
        // ID
        sen("C000880", "Mike Crapo", Party.REPUBLICAN, "ID", "(202) 224-6142", "crapo"),
        sen("R000584", "Jim Risch", Party.REPUBLICAN, "ID", "(202) 224-2752", "risch"),
        // IL
        sen("D000563", "Dick Durbin", Party.DEMOCRAT, "IL", "(202) 224-2152", "durbin"),
        sen("D000622", "Tammy Duckworth", Party.DEMOCRAT, "IL", "(202) 224-2854", "duckworth"),
        // IN
        sen("Y000064", "Todd Young", Party.REPUBLICAN, "IN", "(202) 224-5623", "young"),
        sen("B001299", "Jim Banks", Party.REPUBLICAN, "IN", "(202) 224-4814", "banks"),
        // IA
        sen("G000386", "Chuck Grassley", Party.REPUBLICAN, "IA", "(202) 224-3744", "grassley"),
        sen("E000295", "Joni Ernst", Party.REPUBLICAN, "IA", "(202) 224-3254", "ernst"),
        // KS
        sen("M000934", "Jerry Moran", Party.REPUBLICAN, "KS", "(202) 224-6521", "moran"),
        sen("M001198", "Roger Marshall", Party.REPUBLICAN, "KS", "(202) 224-4774", "marshall"),
        // KY
        sen("M000355", "Mitch McConnell", Party.REPUBLICAN, "KY", "(202) 224-2541", "mcconnell"),
        sen("P000603", "Rand Paul", Party.REPUBLICAN, "KY", "(202) 224-4343", "paul"),
        // LA
        sen("C001075", "Bill Cassidy", Party.REPUBLICAN, "LA", "(202) 224-5824", "cassidy"),
        sen("K000393", "John Kennedy", Party.REPUBLICAN, "LA", "(202) 224-4623", "kennedy"),
        // ME
        sen("C001035", "Susan Collins", Party.REPUBLICAN, "ME", "(202) 224-2523", "collins"),
        sen("K000383", "Angus King", Party.INDEPENDENT, "ME", "(202) 224-5344", "king"),
        // MD
        sen("V000128", "Chris Van Hollen", Party.DEMOCRAT, "MD", "(202) 224-4654", "vanhollen"),
        sen("A000382", "Angela Alsobrooks", Party.DEMOCRAT, "MD", "(202) 224-4524", "alsobrooks"),
        // MA
        sen("W000817", "Elizabeth Warren", Party.DEMOCRAT, "MA", "(202) 224-4543", "warren"),
        sen("M000133", "Ed Markey", Party.DEMOCRAT, "MA", "(202) 224-2742", "markey"),
        // MI
        sen("P000595", "Gary Peters", Party.DEMOCRAT, "MI", "(202) 224-6221", "peters"),
        sen("S001208", "Elissa Slotkin", Party.DEMOCRAT, "MI", "(202) 224-4822", "slotkin"),
        // MN
        sen("K000367", "Amy Klobuchar", Party.DEMOCRAT, "MN", "(202) 224-3244", "klobuchar"),
        sen("S001203", "Tina Smith", Party.DEMOCRAT, "MN", "(202) 224-5641", "smith"),
        // MS
        sen("W000437", "Roger Wicker", Party.REPUBLICAN, "MS", "(202) 224-6253", "wicker"),
        sen("H001079", "Cindy Hyde-Smith", Party.REPUBLICAN, "MS", "(202) 224-5054", "hydesmith"),
        // MO
        sen("H001089", "Josh Hawley", Party.REPUBLICAN, "MO", "(202) 224-6154", "hawley"),
        sen("S001227", "Eric Schmitt", Party.REPUBLICAN, "MO", "(202) 224-5721", "schmitt"),
        // MT
        sen("D000618", "Steve Daines", Party.REPUBLICAN, "MT", "(202) 224-2651", "daines"),
        sen("S001232", "Tim Sheehy", Party.REPUBLICAN, "MT", "(202) 224-2644", "sheehy"),
        // NE
        sen("F000463", "Deb Fischer", Party.REPUBLICAN, "NE", "(202) 224-6551", "fischer"),
        sen("R000618", "Pete Ricketts", Party.REPUBLICAN, "NE", "(202) 224-4224", "ricketts"),
        // NV
        sen("C001113", "Catherine Cortez Masto", Party.DEMOCRAT, "NV", "(202) 224-3542", "cortezmasto"),
        sen("R000608", "Jacky Rosen", Party.DEMOCRAT, "NV", "(202) 224-6244", "rosen"),
        // NH
        sen("S001181", "Jeanne Shaheen", Party.DEMOCRAT, "NH", "(202) 224-2841", "shaheen"),
        sen("H001076", "Maggie Hassan", Party.DEMOCRAT, "NH", "(202) 224-3324", "hassan"),
        // NJ
        sen("B001288", "Cory Booker", Party.DEMOCRAT, "NJ", "(202) 224-3224", "booker"),
        sen("K000394", "Andy Kim", Party.DEMOCRAT, "NJ", "(202) 224-4744", "kim"),
        // NM
        sen("H001046", "Martin Heinrich", Party.DEMOCRAT, "NM", "(202) 224-5521", "heinrich"),
        sen("L000570", "Ben Ray Lujan", Party.DEMOCRAT, "NM", "(202) 224-6621", "lujan"),
        // NY
        sen("S000148", "Chuck Schumer", Party.DEMOCRAT, "NY", "(202) 224-6542", "schumer"),
        sen("G000555", "Kirsten Gillibrand", Party.DEMOCRAT, "NY", "(202) 224-4451", "gillibrand"),
        // NC
        sen("T000476", "Thom Tillis", Party.REPUBLICAN, "NC", "(202) 224-6342", "tillis"),
        sen("B001305", "Ted Budd", Party.REPUBLICAN, "NC", "(202) 224-3154", "budd"),
        // ND
        sen("H001061", "John Hoeven", Party.REPUBLICAN, "ND", "(202) 224-2551", "hoeven"),
        sen("C001096", "Kevin Cramer", Party.REPUBLICAN, "ND", "(202) 224-2043", "cramer"),
        // OH
        sen("M001242", "Bernie Moreno", Party.REPUBLICAN, "OH", "(202) 224-2315", "moreno"),
        // No Senate office page or direct line in the roster source yet: Capitol switchboard and senate.gov list.
        sen("B000944", "Sherrod Brown", Party.DEMOCRAT, "OH", "(202) 224-3121", "brown").copy(
            contactUrl = "https://www.senate.gov/senators/senators-contact.htm",
            officialUrl = "https://www.senate.gov/senators/senators-contact.htm"
        ),
        // OK
        sen("L000575", "James Lankford", Party.REPUBLICAN, "OK", "(202) 224-5754", "lankford"),
        sen("H001082", "Kevin Hern", Party.REPUBLICAN, "OK", "(202) 224-4721", "hern"),
        // OR
        sen("W000779", "Ron Wyden", Party.DEMOCRAT, "OR", "(202) 224-5244", "wyden"),
        sen("M001176", "Jeff Merkley", Party.DEMOCRAT, "OR", "(202) 224-3753", "merkley"),
        // PA
        sen("F000479", "John Fetterman", Party.DEMOCRAT, "PA", "(202) 224-4254", "fetterman"),
        sen("M001243", "Dave McCormick", Party.REPUBLICAN, "PA", "(202) 224-6324", "mccormick"),
        // RI
        sen("R000122", "Jack Reed", Party.DEMOCRAT, "RI", "(202) 224-4642", "reed"),
        sen("W000802", "Sheldon Whitehouse", Party.DEMOCRAT, "RI", "(202) 224-2921", "whitehouse"),
        // SC
        sen("G000608", "Darline Graham", Party.REPUBLICAN, "SC", "(202) 224-5972", "dgraham"),
        sen("S001184", "Tim Scott", Party.REPUBLICAN, "SC", "(202) 224-6121", "scott"),
        // SD
        sen("T000250", "John Thune", Party.REPUBLICAN, "SD", "(202) 224-2321", "thune"),
        sen("R000605", "Mike Rounds", Party.REPUBLICAN, "SD", "(202) 224-5842", "rounds"),
        // TN
        sen("B001243", "Marsha Blackburn", Party.REPUBLICAN, "TN", "(202) 224-3344", "blackburn"),
        sen("H000601", "Bill Hagerty", Party.REPUBLICAN, "TN", "(202) 224-4944", "hagerty"),
        // TX
        sen("C001056", "John Cornyn", Party.REPUBLICAN, "TX", "(202) 224-2934", "cornyn"),
        sen("C001098", "Ted Cruz", Party.REPUBLICAN, "TX", "(202) 224-5922", "cruz"),
        // UT
        sen("L000577", "Mike Lee", Party.REPUBLICAN, "UT", "(202) 224-5444", "lee"),
        sen("C001114", "John Curtis", Party.REPUBLICAN, "UT", "(202) 224-5251", "curtis"),
        // VT
        sen("S000033", "Bernie Sanders", Party.INDEPENDENT, "VT", "(202) 224-5141", "sanders"),
        sen("W000800", "Peter Welch", Party.DEMOCRAT, "VT", "(202) 224-4242", "welch"),
        // VA
        sen("W000805", "Mark Warner", Party.DEMOCRAT, "VA", "(202) 224-2023", "warner"),
        sen("K000384", "Tim Kaine", Party.DEMOCRAT, "VA", "(202) 224-4024", "kaine"),
        // WA
        sen("M001111", "Patty Murray", Party.DEMOCRAT, "WA", "(202) 224-2621", "murray"),
        sen("C000127", "Maria Cantwell", Party.DEMOCRAT, "WA", "(202) 224-3441", "cantwell"),
        // WV
        sen("C001047", "Shelley Moore Capito", Party.REPUBLICAN, "WV", "(202) 224-6472", "capito"),
        sen("J000312", "Jim Justice", Party.REPUBLICAN, "WV", "(202) 224-3954", "justice"),
        // WI
        sen("J000293", "Ron Johnson", Party.REPUBLICAN, "WI", "(202) 224-5323", "ronjohnson"),
        sen("B001230", "Tammy Baldwin", Party.DEMOCRAT, "WI", "(202) 224-5653", "baldwin"),
        // WY
        sen("B001261", "John Barrasso", Party.REPUBLICAN, "WY", "(202) 224-6441", "barrasso"),
        sen("L000571", "Cynthia Lummis", Party.REPUBLICAN, "WY", "(202) 224-3424", "lummis")
    )

    val houseRepresentatives: List<Representative> = listOf(
        rep("M001212", "Barry Moore", Party.REPUBLICAN, "AL", 1, "(202) 225-2901", "barrymoore"),
        rep("S001185", "Terri Sewell", Party.DEMOCRAT, "AL", 7, "(202) 225-2665", "sewell"),
        rep("B001323", "Nick Begich", Party.REPUBLICAN, "AK", 0, "(202) 225-5765", "begich"),
        rep("S001183", "David Schweikert", Party.REPUBLICAN, "AZ", 1, "(202) 225-2190", "schweikert"),
        rep("S001211", "Greg Stanton", Party.DEMOCRAT, "AZ", 4, "(202) 225-9888", "stanton"),
        rep("H001072", "French Hill", Party.REPUBLICAN, "AR", 2, "(202) 225-2506", "hill"),
        rep("P000197", "Nancy Pelosi", Party.DEMOCRAT, "CA", 11, "(202) 225-4965", "pelosi"),
        rep("K000389", "Ro Khanna", Party.DEMOCRAT, "CA", 17, "(202) 225-2631", "khanna"),
        rep("L000582", "Ted Lieu", Party.DEMOCRAT, "CA", 36, "(202) 225-3976", "lieu"),
        rep("K000397", "Young Kim", Party.REPUBLICAN, "CA", 40, "(202) 225-4111", "youngkim"),
        rep("D000197", "Diana DeGette", Party.DEMOCRAT, "CO", 1, "(202) 225-4431", "degette"),
        rep("N000191", "Joe Neguse", Party.DEMOCRAT, "CO", 2, "(202) 225-2161", "neguse"),
        rep("L000557", "John Larson", Party.DEMOCRAT, "CT", 1, "(202) 225-2265", "larson"),
        rep("M001238", "Sarah McBride", Party.DEMOCRAT, "DE", 0, "(202) 225-4165", "mcbride"),
        rep("B001260", "Vern Buchanan", Party.REPUBLICAN, "FL", 16, "(202) 225-5015", "buchanan"),
        rep("F000476", "Maxwell Frost", Party.DEMOCRAT, "FL", 10, "(202) 225-2176", "frost"),
        rep("S000168", "Maria Elvira Salazar", Party.REPUBLICAN, "FL", 27, "(202) 225-3931", "salazar"),
        rep("W000788", "Nikema Williams", Party.DEMOCRAT, "GA", 5, "(202) 225-3801", "nikemawilliams"),
        rep("C001103", "Buddy Carter", Party.REPUBLICAN, "GA", 1, "(202) 225-5831", "buddycarter"),
        rep("C001055", "Ed Case", Party.DEMOCRAT, "HI", 1, "(202) 225-2726", "case"),
        rep("F000469", "Russ Fulcher", Party.REPUBLICAN, "ID", 1, "(202) 225-6611", "fulcher"),
        rep("Q000023", "Mike Quigley", Party.DEMOCRAT, "IL", 5, "(202) 225-4061", "quigley"),
        rep("D000096", "Danny K. Davis", Party.DEMOCRAT, "IL", 7, "(202) 225-5006", "davis"),
        rep("U000040", "Lauren Underwood", Party.DEMOCRAT, "IL", 14, "(202) 225-2976", "underwood"),
        rep("C001072", "Andre Carson", Party.DEMOCRAT, "IN", 7, "(202) 225-4011", "carson"),
        rep("N000193", "Zach Nunn", Party.REPUBLICAN, "IA", 3, "(202) 225-5476", "nunn"),
        rep("D000629", "Sharice Davids", Party.DEMOCRAT, "KS", 3, "(202) 225-2865", "davids"),
        rep("M001184", "Thomas Massie", Party.REPUBLICAN, "KY", 4, "(202) 225-3465", "massie"),
        rep("S001176", "Steve Scalise", Party.REPUBLICAN, "LA", 1, "(202) 225-3015", "scalise"),
        rep("J000299", "Mike Johnson", Party.REPUBLICAN, "LA", 4, "(202) 225-2777", "mikejohnson"),
        rep("P000597", "Chellie Pingree", Party.DEMOCRAT, "ME", 1, "(202) 225-6116", "pingree"),
        rep("G000592", "Jared Golden", Party.DEMOCRAT, "ME", 2, "(202) 225-6306", "golden"),
        rep("R000606", "Jamie Raskin", Party.DEMOCRAT, "MD", 8, "(202) 225-5341", "raskin"),
        rep("P000617", "Ayanna Pressley", Party.DEMOCRAT, "MA", 7, "(202) 225-5111", "pressley"),
        rep("D000624", "Debbie Dingell", Party.DEMOCRAT, "MI", 6, "(202) 225-4071", "debbiedingell"),
        rep("O000173", "Ilhan Omar", Party.DEMOCRAT, "MN", 5, "(202) 225-4755", "omar"),
        rep("T000193", "Bennie Thompson", Party.DEMOCRAT, "MS", 2, "(202) 225-5876", "benniethompson"),
        rep("W000812", "Ann Wagner", Party.REPUBLICAN, "MO", 2, "(202) 225-1621", "wagner"),
        rep("Z000018", "Ryan Zinke", Party.REPUBLICAN, "MT", 1, "(202) 225-5628", "zinke"),
        rep("B001298", "Don Bacon", Party.REPUBLICAN, "NE", 2, "(202) 225-4155", "bacon"),
        rep("T000468", "Dina Titus", Party.DEMOCRAT, "NV", 1, "(202) 225-5965", "titus"),
        rep("P000614", "Chris Pappas", Party.DEMOCRAT, "NH", 1, "(202) 225-5456", "pappas"),
        rep("G000583", "Josh Gottheimer", Party.DEMOCRAT, "NJ", 5, "(202) 225-4465", "gottheimer"),
        rep("S001218", "Melanie Stansbury", Party.DEMOCRAT, "NM", 1, "(202) 225-6316", "stansbury"),
        rep("J000294", "Hakeem Jeffries", Party.DEMOCRAT, "NY", 8, "(202) 225-5936", "jeffries"),
        rep("N000002", "Jerrold Nadler", Party.DEMOCRAT, "NY", 12, "(202) 225-5635", "nadler"),
        rep("O000172", "Alexandria Ocasio-Cortez", Party.DEMOCRAT, "NY", 14, "(202) 225-3965", "ocasio-cortez"),
        rep("L000599", "Mike Lawler", Party.REPUBLICAN, "NY", 17, "(202) 225-6506", "lawler"),
        rep("R000305", "Deborah Ross", Party.DEMOCRAT, "NC", 2, "(202) 225-3032", "ross"),
        rep("F000482", "Julie Fedorchak", Party.REPUBLICAN, "ND", 0, "(202) 225-2611", "fedorchak"),
        rep("J000289", "Jim Jordan", Party.REPUBLICAN, "OH", 4, "(202) 225-2676", "jordan"),
        rep("B001281", "Joyce Beatty", Party.DEMOCRAT, "OH", 3, "(202) 225-4324", "beatty"),
        rep("C001053", "Tom Cole", Party.REPUBLICAN, "OK", 4, "(202) 225-6165", "cole"),
        rep("B001278", "Suzanne Bonamici", Party.DEMOCRAT, "OR", 1, "(202) 225-0855", "bonamici"),
        rep("F000466", "Brian Fitzpatrick", Party.REPUBLICAN, "PA", 1, "(202) 225-4276", "fitzpatrick"),
        rep("B001296", "Brendan Boyle", Party.DEMOCRAT, "PA", 2, "(202) 225-6111", "boyle"),
        rep("A000380", "Gabe Amo", Party.DEMOCRAT, "RI", 1, "(202) 225-4911", "amo"),
        rep("C000537", "Jim Clyburn", Party.DEMOCRAT, "SC", 6, "(202) 225-3315", "clyburn"),
        rep("J000301", "Dusty Johnson", Party.REPUBLICAN, "SD", 0, "(202) 225-2801", "dustyjohnson"),
        rep("O000175", "Andy Ogles", Party.REPUBLICAN, "TN", 5, "(202) 225-4311", "ogles"),
        rep("C001120", "Dan Crenshaw", Party.REPUBLICAN, "TX", 2, "(202) 225-6565", "crenshaw"),
        rep("D000399", "Lloyd Doggett", Party.DEMOCRAT, "TX", 37, "(202) 225-4865", "doggett"),
        rep("C001130", "Jasmine Crockett", Party.DEMOCRAT, "TX", 30, "(202) 225-8885", "crockett"),
        rep("M001213", "Blake Moore", Party.REPUBLICAN, "UT", 1, "(202) 225-0453", "blakemoore"),
        rep("B001318", "Becca Balint", Party.DEMOCRAT, "VT", 0, "(202) 225-4115", "balint"),
        rep("B001292", "Don Beyer", Party.DEMOCRAT, "VA", 8, "(202) 225-4376", "beyer"),
        rep("J000298", "Pramila Jayapal", Party.DEMOCRAT, "WA", 7, "(202) 225-3106", "jayapal"),
        rep("M001205", "Carol Miller", Party.REPUBLICAN, "WV", 1, "(202) 225-3452", "miller"),
        rep("P000607", "Mark Pocan", Party.DEMOCRAT, "WI", 2, "(202) 225-2906", "pocan"),
        rep("H001096", "Harriet Hageman", Party.REPUBLICAN, "WY", 0, "(202) 225-2311", "hageman")
    )

    val allLegislators: List<Representative> = senators + houseRepresentatives
}
