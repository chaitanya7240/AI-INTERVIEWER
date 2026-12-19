package prephire;
import java.time.*;
import java.io.IOException;
import java.util.concurrent.Executors;
import static java.nio.charset.StandardCharsets.UTF_8;
import com.fasterxml.jackson.databind.node.*;
public class JobFeedChecks {
    public static void main(String[] args) throws Exception {
        var opening = new JobFeed.Job("sample", "1", "Example", "Java Developer", "India",
                "https://example.com/1", null, null, null, null, new JobFeed.Summary("0-1", "Java SQL"));
        if (!opening.skills().equals(java.util.List.of("Java", "SQL"))) throw new AssertionError(opening.skills());
        var skills = ResumeSkills.names("Java, Java. No experience with Python.", true);
        if (!skills.equals(java.util.List.of("Java"))) throw new AssertionError(skills);
        var board = new JobFeed.Board("sample","Sample","careers.example.com");
        var input = Questions.JSON.createObjectNode();
        var jobs = input.putArray("jobs");
        ObjectNode job = jobs.addObject().put("id",1).put("title","Tester").put("internal_job_id",101)
            .put("absolute_url","https://careers.example.com/1")
            .put("first_published","2026-12-16T18:29:59Z")
            .put("updated_at","2026-12-17T07:00:00Z");
        job.putObject("location").put("name","Hyderabad; Hyderabad");
        jobs.add(job.deepCopy());
        jobs.add(job.deepCopy().put("id",2).put("first_published","2026-12-16T18:30:00Z"));
        jobs.add(job.deepCopy().put("id",3).putNull("first_published"));
        jobs.add(job.deepCopy().put("id",4).put("application_deadline","2026-12-17T10:00:00Z"));
        jobs.add(job.deepCopy().put("id",5).put("first_published","2026-12-17T11:00:00Z"));
        jobs.add(job.deepCopy().put("id",6).put("absolute_url","https://careers.example.com.untrusted.com/6"));
        jobs.add(job.deepCopy().put("id",7).put("absolute_url","javascript:alert(7)"));
        jobs.add(job.deepCopy().put("id",8).putNull("internal_job_id"));
        ObjectNode foreign = job.deepCopy().put("id",9);
        foreign.putObject("location").put("name","Indianapolis, Indiana");
        jobs.add(foreign);
        var result = JobFeed.readBoard(board,input,Instant.parse("2026-12-17T10:00:00Z"));
        if (result.size()!=3 || !result.get(0).location().equals("Hyderabad")
            || !result.get(0).posted().equals(LocalDate.parse("2026-12-16"))
            || !result.get(1).posted().equals(LocalDate.parse("2026-12-17"))
            || result.get(2).posted()!=null) throw new AssertionError(result);
        if (!JobFeed.plainText("&lt;p&gt;Java &amp;amp; SQL&lt;/p&gt;&lt;ul&gt;&lt;li&gt;React&lt;/li&gt;&lt;/ul&gt;")
               .equals("Java & SQL\nReact")) throw new AssertionError();
        System.out.println("Passed IST midnight boundary, first posted vs updated, undated, expired, future, duplicates, location, safe links and HTML-to-text checks.");
        try (var pages = Executors.newFixedThreadPool(2)) {
            var careers = new IndiaCareers(url -> {
                if (url.endsWith("offset=0")) return """
                    {"hits":101, "jobs":[
                      {"id_icims":"SF123","title":"Support","country_code":"IND","posted_date":"January 3, 2020",
                       "location":"IN, TS, Hyderabad","job_path":"/en/jobs/SF123/support","basic_qualifications":"<b>SQL</b>"},
                      {"id_icims":"2","country_code":"US","title":"Tester","job_path":"/en/jobs/2/tester"},
                      {"id_icims":"3","country_code":"IND","title":"Tester","job_path":"https://example.net/3"},
                      {"id_icims":"4","country_code":"IND","title":"Tester","job_path":"/en/jobs/4/tester",
                       "posted_date":"January 1, 2999"}
                    ]}
                    """.getBytes(UTF_8);
                if (url.endsWith("offset=100")) return """
                    {"hits":101,"jobs":[
                      {"id_icims":"SF123","title":"Support","country_code":"IND","job_path":"/en/jobs/SF123/support"},
                      {"id_icims":"51","title":"Support","country_code":"IND","job_path":"/en/jobs/51/support"}
                    ]}
                    """.getBytes(UTF_8);
                if (url.endsWith("results/?location=India")) return """
                    <span>21</span>  jobs matched
                    <h3>Cloud Engineer</h3><i>place</i><span>Chennai, India</span><span>; Mumbai, India</span>
                    <a href="jobs/results/142918993835893446-cloud-engineer?location=India"></a>
                    """.getBytes(UTF_8);
                if (url.endsWith("&page=2")) throw new IOException("Test a partial result");
                if (url.contains("142918993835893446-cloud-engineer?")) return """
                    <h3>Minimum qualifications:</h3><ul><li>Java</li></ul>
                    <h3>Responsibilities</h3><ul><li>Build apps</li></ul><div>Unrelated text</div>
                    """.getBytes(UTF_8);
                if (url.endsWith("/sitemap.xml")) return """
                    <urlset><url><loc>https://careers.wipro.com/job/Greater-Noida-Cloud-&amp;-Data-IND-201318/309/</loc>
                    <lastmod>2025-04-03</lastmod></url>
                    <url><loc>https://careers.wipro.com/job/Houston-Analyst-USA-77002/310/</loc></url>
                    <url><loc>https://careers.wipro.com.other.com/job/Delhi-Analyst-IND/311/</loc></url></urlset>
                    """.getBytes(UTF_8);
                if (url.endsWith("/309/")) return """
                    <span itemprop="description">Build APIs</span>
                    <span itemprop="description">Mandatory skills: Java</span><div>Other roles</div>
                    """.getBytes(UTF_8);
                throw new AssertionError(url);
            }, pages);
            var amazon = careers.amazon(new JobFeed.Board("amazon","Amazon","www.amazon.jobs"));
            var support = amazon.jobs().getFirst();
            if (!amazon.partial() || amazon.jobs().size()!=2 || !support.id().equals("SF123")
                    || !support.location().equals("Hyderabad, India") || !support.posted().equals(LocalDate.of(2020,1,3))
                    || !careers.description(support).equals("SQL") || amazon.jobs().getLast().posted()!=null)
                throw new AssertionError(amazon);
            var google = careers.google(new JobFeed.Board("google","Google","www.google.com"));
            var cloud = google.jobs().getFirst();
            if (!google.partial() || google.jobs().size()!=1 || !cloud.id().equals("142918993835893446")
                    || !cloud.location().equals("Chennai, India; Mumbai, India") || cloud.posted()!=null
                    || !careers.description(cloud).endsWith("Build apps")) throw new AssertionError(google);
            var wipro = careers.wipro(new JobFeed.Board("wipro","Wipro","careers.wipro.com"));
            var data = wipro.jobs().getFirst();
            if (wipro.partial() || wipro.jobs().size()!=1 || data.posted()!=null
                    || !data.title().equals("Cloud & Data") || !data.location().equals("Greater Noida, India")
                    || !careers.description(data).endsWith("Mandatory skills: Java"))
                throw new AssertionError(wipro);
            System.out.println("Passed Amazon, Google and Wipro listing, pagination, partial response and description checks.");
            var local = new IndiaCareers(url -> {
                if (url.startsWith("https://www.kpit.com/")) return """
                    <div class="search_left_data"><h3>Graduate Engineer</h3>
                    <span class="job-loaction">Pune</span><span class="job-exp">Exp 0-1 years</span>
                    <p class="skills-txt">CAN &amp; Linux</p>
                    <a href="https://talentojo.kpit.com/tojo/app/job-apply/#/Career%20Portal/202">Apply</a></div>
                    <div class="search_left_data"><h3>Bad link</h3><span class="job-loaction">Pune</span>
                    <a href="https://talentojo.kpit.com.other.com/tojo/app/job-apply/#/Career%20Portal/303">Apply</a></div>
                    """.getBytes(UTF_8);
                if (url.startsWith("https://careers.techmahindra.com/")) return """
                    <span>IT</span><div>Test Engineer</div><p><b>Skills: </b>Java<br/>
                    <b>Experience: </b>2 - 4 Years<br/><b>Location: </b>CHENNAI</p>
                    <span>IT</span><div>Ops</div><p>Skill Set : SQL Experience : 1 - 2 Years Location : SYDNEY</p>
                    """.getBytes(UTF_8);
                if (url.startsWith("https://careers.ltm.com/search/") || url.startsWith("https://jobs.ltts.com/go/"))
                    return """
                    <tr class="data-row"><td><a href="/job/Bangalore-Developer/1371802266/" class="jobTitle-link">Developer</a></td>
                    <td><span class="jobLocation"> Bangalore, IN </span><span class="jobDate">Jan 2, 2020 </span></td></tr>
                    """.getBytes(UTF_8);
                if (url.endsWith("postings?country=in&limit=100")) return """
                    {"totalFound":2,"content":[
                      {"id":"123","name":"Analyst","location":{"country":"in","city":"Chennai"},
                       "releasedDate":"2020-01-01T19:00:00Z"},
                      {"id":"456","name":"Analyst","location":{"country":"us","city":"Houston"}}]}
                    """.getBytes(UTF_8);
                if (url.endsWith("/postings/123")) return """
                    {"id":"123","jobAd":{"sections":{"qualifications":{"text":"<p>SQL</p>"}}}}
                    """.getBytes(UTF_8);
                throw new AssertionError(url);
            }, pages);
            var kpit = local.kpit(new JobFeed.Board("kpit","KPIT","talentojo.kpit.com"));
            var entry = kpit.jobs().getFirst();
            if (!kpit.partial() || kpit.jobs().size()!=1 || !entry.id().equals("202") || entry.posted()!=null
                    || !entry.summary().experience().equals("0-1 years") || !local.description(entry).contains("CAN & Linux"))
                throw new AssertionError(kpit);
            var tech = local.techMahindra(new JobFeed.Board("techm","Tech Mahindra","careers.techmahindra.com"));
            if (tech.partial() || tech.jobs().size()!=1 || !tech.jobs().getFirst().summary().skills().equals("Java")
                    || !tech.jobs().getFirst().url().endsWith("#:~:text=Test%20Engineer")) throw new AssertionError(tech);
            for (var b : java.util.List.of(new JobFeed.Board("ltm","LTM","careers.ltm.com"),
                    new JobFeed.Board("ltts","LTTS","jobs.ltts.com"))) {
                var india = local.indiaSearch(b).jobs().getFirst();
                if (!india.url().startsWith("https://" + b.host() + "/job/") || !india.posted().equals(LocalDate.of(2020,1,2))
                        || !india.location().equals("Bangalore, India")) throw new AssertionError(india);
            }
            var smart = local.smart(JobFeed.Board.smart("Freshworks","Freshworks"));
            var analyst = smart.jobs().getFirst();
            if (smart.jobs().size()!=1 || !analyst.posted().equals(LocalDate.of(2020,1,2))
                    || !local.smartDescription(analyst).equals("SQL")) throw new AssertionError(smart);
            String root = "https://careers.cognizant.com/india-en/jobs/";
            String card = """
                    <div class="card card-job" data-id="0000123"><div class="card-body">
                    <h2><a class="stretched-link js-view-job" href="/india-en/jobs/0000123/java-qa/">Java &amp; QA</a></h2>
                    <ul class="list-inline job-meta"><li class="list-inline-item">Chennai, Tamil Nadu, India</li></ul></div></div>
                    """;
            var cts = new IndiaCareers(url -> {
                if (url.equals(root + "?location=India&cname=India"))
                    return ("of <strong>11</strong> matching jobs" + card + card
                        + card.replace("0000123", "456").replace("Chennai, Tamil Nadu, India", "Indianapolis, United States")
                        + card.replace("0000123", "777").replace("href=\"/", "href=\"https://other.example/")).getBytes(UTF_8);
                if (url.equals(root + "?page=2&location=India&cname=India"))
                    return ("of <strong>11</strong> matching jobs" + card.replace("0000123", "999")).getBytes(UTF_8);
                if (url.equals(root + "0000123/java-qa/"))
                    return "<article class=\"cms-content\"><p>Java &amp; SQL</p></article>Footer".getBytes(UTF_8);
                throw new AssertionError(url);
            }, pages);
            var cognizant = cts.cognizant(new JobFeed.Board("cognizant","Cognizant","careers.cognizant.com"));
            var first = cognizant.jobs().getFirst();
            if (!cognizant.partial() || cognizant.jobs().size()!=2 || !first.id().equals("0000123")
                    || !cognizant.jobs().getLast().id().equals("999") || !first.title().equals("Java & QA")
                    || first.posted()!=null || !cts.description(first).equals("Java & SQL"))
                throw new AssertionError(cognizant);
            var employers = JobFeed.employers();
            for (String name : java.util.List.of("Cognizant", "PhonePe", "Swiggy", "ServiceNow", "T-Systems India",
                    "WNS Global Services", "Visa", "NCS", "Avaloq", "AbbVie", "Konecranes", "Rotork"))
                if (employers.stream().filter(e -> e.name().equals(name) && !e.board().isEmpty()).count()!=1)
                    throw new AssertionError("Missing or duplicate board " + name);
            System.out.println("Passed Cognizant India checks. Companies: " + employers.size()
                    + ", automatic: " + employers.stream().filter(e -> !e.board().isEmpty()).count());
            Questions.COMPANIES.fieldNames().forEachRemaining(name -> {
                if (employers.stream().noneMatch(e -> e.name().equals(name) || e.name().equals("LTM (" + name + ")")))
                    throw new AssertionError("Missing practice employer " + name);
            });
            if (employers.stream().noneMatch(e -> e.name().startsWith("L&T (") && e.board().isEmpty())
                    || employers.stream().anyMatch(e -> (e.board().isEmpty() || !e.site().isEmpty()) && !e.site().startsWith("https://")))
                throw new AssertionError("Invalid employer directory");
            System.out.println("Passed KPIT, Tech Mahindra, LTM, LTTS, SmartRecruiters and company directory checks.");
        }
    }
}
