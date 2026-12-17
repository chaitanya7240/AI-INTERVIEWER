package prephire;

/** Hypothetical practice cases for the roles in COMPANY_ROLES.json. */
record RolePractice(String skill, String task) {
    static RolePractice forRole(String role) {
        return switch (role) {
            case "Java Developer" -> new RolePractice("Java", "prevent duplicate requests from creating two records in a Java service");
            case "Backend Dev" -> new RolePractice("Spring Boot", "validate API requests and return helpful error responses");
            case "Web Developer" -> new RolePractice("JavaScript", "fix a web form that sometimes submits twice");
            case "AEM" -> new RolePractice("AEM", "investigate why an updated page appears in author preview but not on the published site");
            case "Full Stack" -> new RolePractice("React", "keep the page in sync with the API after a failed update");
            case "QA Engineer", "Testing", "QA Specialist", "QA" ->
                    new RolePractice("Manual testing", "design test cases for a new sign-in flow");
            case "Automation" -> new RolePractice("Selenium", "automate a browser test that fails intermittently");
            case "Database" -> new RolePractice("SQL", "detect duplicate records after a nightly data import");
            case "Data Engineer", "Data Eng", "Data Platform" ->
                    new RolePractice("Data engineering", "recover a failed overnight data pipeline without loading the same records twice");
            case "Data Scientist" -> new RolePractice("Machine learning", "check whether a prediction model works on new data");
            case "Risk Analyst" -> new RolePractice("Risk analysis", "prioritize unusual payments for review while limiting false alarms");
            case "Data Analyst", "Analyst", "Senior Analyst", "IT Analyst" ->
                    new RolePractice("Data analysis", "investigate why two dashboards show different daily totals");
            case "Security", "Security Analyst", "Cybersecurity", "Security Associate" ->
                    new RolePractice("Cybersecurity", "respond to unusual sign-in alerts and help the account owner regain secure access");
            case "Network", "Network Admin" ->
                    new RolePractice("Networking", "diagnose intermittent connection failures between two offices");
            case "Infrastructure", "System Admin", "System Ops", "System Engineer" ->
                    new RolePractice("System administration", "restore a slow server after a deployment and identify the resource bottleneck");
            case "Cloud Associate", "Cloud Computing", "Cloud Architect", "Cloud Eng" ->
                    new RolePractice("Cloud computing", "keep the service available if one availability zone goes offline");
            case "AWS Associate" -> new RolePractice("AWS", "scale the application on AWS to handle a sudden traffic spike");
            case "Cloud Support" -> new RolePractice("Cloud support", "find why a cloud workload cannot reach its storage service");
            case "DevOps" -> new RolePractice("DevOps", "deploy a service update without interrupting active users");
            case "Technical Support", "Support" ->
                    new RolePractice("Troubleshooting", "help a customer who can sign in but cannot access their workspace");
            case "Customer Success" -> new RolePractice("Customer success", "help a customer whose team has stopped using a feature after onboarding");
            case "Mobile Dev" -> new RolePractice("Mobile development", "preserve unsaved form data when a phone loses connectivity");
            case "Embedded C" -> new RolePractice("Embedded C", "handle missing sensor readings on a device with limited memory");
            case "IoT" -> new RolePractice("IoT", "keep sensor data reliable when devices lose their network connection");
            case "SAP Consultant" -> new RolePractice("SAP", "resolve a mismatch between an approved purchase order and its invoice");
            case "Consultant", "IS/IT Engineer" ->
                    new RolePractice("Requirements analysis", "resolve conflicting requirements from two teams before a rollout");
            case "SDE", "SDE-1", "Software Developer", "Software Engineer", "Developer",
                    "Specialist Programmer", "Prime", "Turbo", "GenC Pro" ->
                    new RolePractice("Data structures", "make a slow record search faster as the dataset grows");
            case "Digital", "Digital Specialist", "GenC Elevate", "AADA", "Product Engineer" ->
                    new RolePractice("API design", "design an API that returns a large list of results in smaller pages");
            case "Ninja", "GenC", "Elite NTH", "Project Engineer", "ASE", "Graduate Trainee",
                    "Associate Engineer", "Associate IT Engineer", "Associate Software Engineer" ->
                    new RolePractice("Software development", "fix an error that occurs when a required input is empty");
            default -> throw new IllegalArgumentException("No practice case for role " + role);
        };
    }

    String scenario(String company, String role) {
        String project = switch (company) {
            case "Zoho" -> "a customer management app";
            case "TCS" -> "a bank's customer portal";
            case "Infosys" -> "a retail order platform";
            case "Cognizant" -> "an appointment booking system";
            case "Wipro" -> "an enterprise service desk";
            case "Accenture" -> "a client onboarding portal";
            case "HCL" -> "an employee self-service portal";
            case "Freshworks" -> "a support ticket system";
            case "PayPal" -> "a payment dashboard";
            case "Amazon" -> "an order tracking service";
            case "IBM" -> "a cloud monitoring platform";
            case "Capgemini" -> "a logistics management system";
            case "Ford" -> "a vehicle maintenance app";
            case "Renault Nissan" -> "a vehicle diagnostics system";
            case "Caterpillar" -> "an equipment monitoring platform";
            case "Google" -> "a shared document search service";
            case "Microsoft" -> "a team collaboration platform";
            case "Oracle" -> "a managed database dashboard";
            case "Adobe" -> "a digital asset library";
            case "Salesforce" -> "a sales lead tracker";
            case "Cisco" -> "a branch network monitoring console";
            case "SAP" -> "an inventory planning system";
            case "ServiceNow" -> "an incident management portal";
            case "Dell Technologies" -> "a device support platform";
            case "Intel", "NVIDIA" -> "a hardware performance dashboard";
            case "Qualcomm", "Ericsson", "Nokia" -> "a mobile connectivity monitoring service";
            case "Palo Alto Networks", "Fortinet" -> "a network security dashboard";
            case "CrowdStrike" -> "a device security alert system";
            case "Kyndryl" -> "a managed infrastructure service";
            case "Tech Mahindra" -> "a telecom service portal";
            case "LTIMindtree", "Mphasis" -> "a bank's digital onboarding service";
            case "Hexaware", "Coforge" -> "a travel reservation platform";
            case "Persistent Systems" -> "a cloud application migration";
            case "Tata Elxsi", "KPIT" -> "a connected vehicle platform";
            case "Deloitte", "EY", "PwC", "KPMG" -> "a client audit and reporting portal";
            case "Flipkart", "Meesho", "Walmart Global Tech" -> "an online retail checkout service";
            case "Razorpay" -> "a merchant payment service";
            case "JPMorgan Chase" -> "a transaction review platform";
            default -> "a new customer portal";
        };
        return "Imagine joining " + company + " in the " + role + " role to work on " + project
                + ". Your task is to " + task + ".";
    }
}
