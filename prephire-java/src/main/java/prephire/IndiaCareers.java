package prephire;

import java.io.IOException;
import java.net.URLDecoder;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;
import static java.nio.charset.StandardCharsets.UTF_8;
import static prephire.JobFeed.*;

/** Public India job searches and the employer's own published job index. */
final class IndiaCareers {
    private static final String SMART_API = "https://api.smartrecruiters.com/v1/companies/";
    private static final String AMAZON_SEARCH = "https://www.amazon.jobs/en/search.json?country=IND&loc_query=India&sort=recent&result_limit=100&offset=";
    private static final DateTimeFormatter AMAZON_DAY = DateTimeFormatter.ofPattern("MMMM d, uuuu", Locale.ENGLISH);
    private static final String GOOGLE_BASE = "https://www.google.com/about/careers/applications/";
    private static final Pattern GOOGLE_TOTAL = Pattern.compile(">([\\d,]+)</span>\\s+jobs matched");
    private static final Pattern GOOGLE_LINK = Pattern.compile("href=\"(jobs/results/(\\d{1,18})-[A-Za-z0-9-]+)[?\"]");
    private static final Pattern PLACE = Pattern.compile(">place</i>\\s*((?:<span[^>]*>[^<]+</span>)+)");
    private static final Pattern WIPRO_LINK = Pattern.compile(
            "<loc>(https://careers\\.wipro\\.com/job/([\\w%.&;-]+?)-IND(?:-[\\w%.-]*)?/(\\d{1,18})/)</loc>");

    interface Fetch {
        byte[] get(String url) throws IOException, InterruptedException;
    }

    private final Fetch fetch;
    private final ExecutorService pages;

    IndiaCareers(Fetch fetch, ExecutorService pages) {
        this.fetch = fetch;
        this.pages = pages;
    }

    private record Page(int total, List<Job> jobs) {}
    private interface Search {
        Page get(int index) throws IOException, InterruptedException;
    }

    // Bound the number of requests even if the source returns a bad result count.
    private Batch search(int pageSize, Search search) throws IOException, InterruptedException {
        Page first = search.get(0);
        int count = Math.min(50, Math.ceilDiv(first.total(), pageSize));
        var pending = new ArrayList<Future<Page>>();
        for (int i = 1; i < count; i++) {
            int index = i;
            pending.add(pages.submit(() -> search.get(index)));
        }
        Map<String, Job> jobs = new LinkedHashMap<>();
        for (var job : first.jobs()) jobs.put(job.id(), job);
        boolean partial = false;
        for (var page : pending) {
            try {
                for (var job : page.get().jobs()) jobs.putIfAbsent(job.id(), job);
            } catch (ExecutionException failedPage) {
                partial = true;
            }
        }
        return new Batch(List.copyOf(jobs.values()), partial || jobs.size() < first.total());
    }


    private static String capture(Pattern pattern, String html) {
        var match = pattern.matcher(html);
        return match.find() ? plainText(match.group(1)).replaceAll("\\s+", " ").strip() : "";
    }

    private static final Pattern KPIT_TITLE = Pattern.compile("<h3>([^<]+)</h3>");
    private static final Pattern KPIT_CITY = Pattern.compile("class=\"job-loaction\">([^<]+)");
    private static final Pattern KPIT_EXP = Pattern.compile("class=\"job-exp\">\\s*(?:Exp\\s+)?([^<]+)");
    private static final Pattern KPIT_SKILLS = Pattern.compile("(?s)class=\"skills-txt\">(.*?)</p>");
    private static final Pattern KPIT_LINK = Pattern.compile(
            "href=\"(https://talentojo\\.kpit\\.com/tojo/app/job-apply/#/Career%20Portal/(\\d{1,18}))\"");

    Batch kpit(Board board) throws IOException, InterruptedException {
        String html = new String(fetch.get("https://www.kpit.com/job-listing/?country=India&show_all=1"), UTF_8);
        var jobs = new LinkedHashMap<String, Job>();
        boolean partial = false;
        for (String card : html.split("class=\"search_left_data\"")) {
            if (!card.contains("job-loaction")) continue;
            var link = KPIT_LINK.matcher(card);
            String title = capture(KPIT_TITLE, card);
            String city = capture(KPIT_CITY, card);
            if (!link.find() || title.isBlank() || !LOCATION.matcher(city).find()) {
                partial = true;
                continue;
            }
            var summary = new Summary(capture(KPIT_EXP, card), capture(KPIT_SKILLS, card));
            jobs.put(link.group(2), new Job(board.slug(), link.group(2), board.company(), title, city + ", India",
                    link.group(1), null, null, null, null, summary));
        }
        if (jobs.isEmpty() && !html.toLowerCase(Locale.ROOT).contains("no jobs found"))
            throw new IOException("Missing KPIT listings");
        return new Batch(List.copyOf(jobs.values()), partial);
    }

    private static final Pattern TECH_CARD = Pattern.compile(
            "(?is)<span>\\s*(?:IT|BPS)\\s*</span>\\s*<div[^>]*>([^<]+)</div>\\s*<p[^>]*>(.*?)</p>");
    private static final Pattern TECH_INFO = Pattern.compile(
            "(?i)^Skill(?:s| Set)\\s*:\\s*(.*?)\\s*Experience\\s*:\\s*(.*?)\\s*Location\\s*:\\s*(.+)$");

    Batch techMahindra(Board board) throws IOException, InterruptedException {
        var jobs = new LinkedHashMap<String, Job>();
        boolean partial = false;
        // Both public pages display a selection. Application buttons require a browser session.
        for (String path : List.of("/", "/currentopportunity.aspx")) {
            String url = "https://" + board.host() + path;
            String html;
            try {
                html = new String(fetch.get(url), UTF_8);
            } catch (IOException unavailable) {
                partial = true;
                continue;
            }
            var cards = TECH_CARD.matcher(html);
            int read = 0;
            while (cards.find()) {
                String title = plainText(cards.group(1)).replaceAll("\\s+", " ");
                var info = TECH_INFO.matcher(plainText(cards.group(2)).replaceAll("\\s+", " "));
                if (title.isBlank() || !info.find()) {
                    partial = true;
                    continue;
                }
                read++;
                String city = info.group(3).strip();
                if (!LOCATION.matcher(city).find()) continue;
                var summary = new Summary(info.group(2), info.group(1));
                // Identify the visible card; no session state or form actions are replayed.
                String key = title + "\n" + city + "\n" + summary;
                String id = UUID.nameUUIDFromBytes(key.getBytes(UTF_8)).toString().replace("-", "");
                String highlight = java.net.URLEncoder.encode(title, UTF_8).replace("+", "%20").replace("-", "%2D");
                jobs.putIfAbsent(id, new Job(board.slug(), id, board.company(), title, city + ", India",
                        url + "#:~:text=" + highlight, null, null, null, null, summary));
            }
            if (read == 0) partial = true;
        }
        return new Batch(List.copyOf(jobs.values()), partial);
    }

    private static final Pattern INDIA_ROW = Pattern.compile("(?s)<tr class=\"data-row\"[^>]*>(.*?)</tr>");
    private static final Pattern INDIA_JOB = Pattern.compile(
            "<a href=\"(/job/[\\w%&;.-]+/(\\d{1,18})/)\" class=\"jobTitle-link\">([^<]+)</a>");
    private static final Pattern INDIA_PLACE = Pattern.compile("class=\"jobLocation\">([^<]+)");
    private static final Pattern INDIA_DATE = Pattern.compile("class=\"jobDate\">([^<]+)");
    private static final Pattern INDIA_TOTAL = Pattern.compile("Results <b>[^<]+</b> of <b>([\\d,]+)</b>");
    private static final DateTimeFormatter SHORT_DAY = DateTimeFormatter.ofPattern("MMM d, uuuu", Locale.ENGLISH);

    Batch indiaSearch(Board board) throws IOException, InterruptedException {
        String base = "https://" + board.host();
        String searchUrl = base + (board.slug().equals("ltm")
                ? "/search/?q=&locationsearch=India&optionsFacetsDD_country=IN" : "/go/INDIA/4590610/");
        LocalDate today = LocalDate.now(INDIA);
        return search(25, index -> {
            String url = searchUrl + (index == 0 ? "" : (searchUrl.contains("?") ? "&" : "?") + "startrow=" + index * 25);
            String html = new String(fetch.get(url), UTF_8);
            var rows = INDIA_ROW.matcher(html);
            List<Job> jobs = new ArrayList<>();
            int count = 0;
            while (rows.find()) {
                count++;
                String row = rows.group(1);
                var link = INDIA_JOB.matcher(row);
                String place = capture(INDIA_PLACE, row);
                if (!link.find() || !place.endsWith(", IN")) continue;
                LocalDate posted = null;
                try {
                    posted = LocalDate.parse(capture(INDIA_DATE, row), SHORT_DAY);
                    if (posted.isAfter(today)) continue;
                } catch (DateTimeException missingDate) {
                    // Keep undated jobs out of the date filters.
                }
                String location = place.substring(0, place.length() - 4) + ", India";
                jobs.add(new Job(board.slug(), link.group(2), board.company(), plainText(link.group(3)),
                        location, base + link.group(1).replace("&amp;", "&"), null, posted, null));
            }
            String total = capture(INDIA_TOTAL, html).replace(",", "");
            if (count == 0 && total.isEmpty() && !html.contains("There are currently no open positions"))
                throw new IOException("Missing India results");
            return new Page(total.isEmpty() ? count : Integer.parseInt(total), jobs);
        });
    }

    Batch smart(Board board) throws IOException, InterruptedException {
        Instant now = Instant.now();
        return search(100, index -> {
            String url = SMART_API + board.slug() + "/postings?country=in&limit=100"
                    + (index == 0 ? "" : "&offset=" + index * 100);
            var data = Questions.JSON.readTree(fetch.get(url));
            if (data == null || !data.path("content").isArray() || data.path("totalFound").asInt(-1) < 0)
                throw new IOException("Missing SmartRecruiters postings");
            List<Job> jobs = new ArrayList<>();
            for (var row : data.path("content")) {
                var location = row.path("location");
                String id = row.path("id").asText("");
                String title = row.path("name").asText("").strip();
                Instant published = timestamp(row.path("releasedDate"));
                if (!"in".equalsIgnoreCase(location.path("country").asText()) || title.isEmpty()
                        || !id.matches("[0-9]{1,18}") || published != null && published.isAfter(now)) continue;
                String city = location.path("city").asText("").strip();
                String place = city.isEmpty() ? "India" : city + ", India";
                String link = "https://" + board.host() + "/" + board.slug() + "/" + id;
                jobs.add(new Job(board.slug(), id, board.company(), title, place, link, published,
                        published == null ? null : published.atZone(INDIA).toLocalDate(), null));
            }
            return new Page(data.path("totalFound").asInt(), jobs);
        });
    }

    String smartDescription(Job job) throws IOException, InterruptedException {
        var data = Questions.JSON.readTree(fetch.get(SMART_API + job.board() + "/postings/" + job.id()));
        if (data == null || !job.id().equals(data.path("id").asText())) return "";
        var sections = data.path("jobAd").path("sections");
        return plainText(String.join("\n", sections.path("qualifications").path("text").asText(""),
                sections.path("jobDescription").path("text").asText(""),
                sections.path("additionalInformation").path("text").asText("")));
    }

    Batch amazon(Board board) throws IOException, InterruptedException {
        LocalDate today = LocalDate.now(INDIA);
        return search(100, index -> {
            var data = Questions.JSON.readTree(fetch.get(AMAZON_SEARCH + (100 * index)));
            if (data == null || !data.path("jobs").isArray() || data.path("hits").asInt(-1) < 0)
                throw new IOException("Missing Amazon results");
            List<Job> jobs = new ArrayList<>();
            for (var row : data.path("jobs")) {
                String id = row.path("id_icims").asText("");
                String path = row.path("job_path").asText("");
                String title = row.path("title").asText("").strip();
                if (!row.path("country_code").asText().equals("IND") || title.isEmpty()
                        || !path.startsWith("/en/jobs/" + id + "/") || !path.matches("/en/jobs/[A-Za-z0-9]{1,32}/[\\w%-]+")) continue;
                LocalDate posted = null;
                try {
                    posted = LocalDate.parse(row.path("posted_date").asText(""), AMAZON_DAY);
                    if (posted.isAfter(today)) continue;
                } catch (DateTimeException unknownDate) {
                    // A listing with no reliable date is still searchable in All open jobs.
                }
                String location = row.path("location").asText("India").replaceFirst("^IN, [A-Z]{2}, (.+)$", "$1, India");
                // Keep the provided requirements server-side. Amazon detail links can redirect to a new domain.
                String description = String.join("\n", row.path("basic_qualifications").asText(""),
                        row.path("preferred_qualifications").asText(""), row.path("description").asText(""));
                jobs.add(new Job(board.slug(), id, board.company(), title, location, "https://" + board.host() + path,
                        null, posted, null, description, null));
            }
            return new Page(data.path("hits").asInt(), jobs);
        });
    }

    Batch google(Board board) throws IOException, InterruptedException {
        return search(20, index -> {
            String url = GOOGLE_BASE + "jobs/results/?location=India" + (index == 0 ? "" : "&page=" + (index + 1));
            String html = new String(fetch.get(url), UTF_8);
            var total = GOOGLE_TOTAL.matcher(html);
            if (!total.find()) throw new IOException("Missing Google results");
            var links = GOOGLE_LINK.matcher(html);
            List<Job> jobs = new ArrayList<>();
            int previous = 0;
            while (links.find()) {
                int heading = html.lastIndexOf("<h3", links.start());
                if (heading < previous) continue;
                String card = html.substring(heading, links.start());
                previous = links.end();
                int end = card.indexOf("</h3>");
                if (end < 0) continue;
                String title = plainText(card.substring(0, end));
                var places = PLACE.matcher(card);
                String location = places.find() ? plainText(places.group(1)).replaceFirst("(; \\+\\d+ more)+$", "") : "";
                if (title.isEmpty()) continue;
                // The India search can show two other locations before a collapsed list.
                if (!location.contains("India")) location = "India (multiple locations)";
                jobs.add(new Job(board.slug(), links.group(2), board.company(), title, location,
                        GOOGLE_BASE + links.group(1) + "?location=India", null, null, null));
            }
            return new Page(Integer.parseInt(total.group(1).replace(",", "")), jobs);
        });
    }

    private static final String COGNIZANT = "https://careers.cognizant.com";
    private static final Pattern COG_TOTAL = Pattern.compile(
            "(?i)\\bof(?:\\s|<[^>]*>|&nbsp;)*([0-9,]+)(?:\\s|<[^>]*>|&nbsp;)*matching jobs?");
    private static final Pattern COG_LINK = Pattern.compile(
            "(?is)\\bhref\\s*=\\s*[\"'](?:https://careers\\.cognizant\\.com)?(/india-en/jobs/([a-z0-9]{1,32})/[a-z0-9_%-]+/)[\"'][^>]*>(.*?)</a>");
    private static final Pattern COG_PLACE = Pattern.compile(
            "(?is)<ul\\b[^>]*\\bjob-meta\\b[^>]*>.*?<li\\b[^>]*>(.*?)</li>");
    private static final Pattern COG_DESCRIPTION = Pattern.compile(
            "(?is)<article\\b[^>]*\\bcms-content\\b[^>]*>(.*?)</article>");

    Batch cognizant(Board board) throws IOException, InterruptedException {
        return search(10, index -> {
            String url = COGNIZANT + "/india-en/jobs/?" + (index == 0 ? "" : "page=" + (index + 1) + "&")
                    + "location=India&cname=India";
            String html;
            try {
                html = new String(fetch.get(url), UTF_8);
            } catch (IOException failure) {
                if (index == 0) System.getLogger("prephire.jobs").log(System.Logger.Level.WARNING,
                        "Cognizant India unavailable: " + failure.getClass().getSimpleName() + " " + failure.getMessage());
                throw failure;
            }
            String total = capture(COG_TOTAL, html).replace(",", "");
            var jobs = new ArrayList<Job>();
            for (String card : html.split("(?i)(?=<h2\\b)")) {
                var link = COG_LINK.matcher(card);
                if (!link.find()) continue;
                String title = plainText(link.group(3)).replaceAll("\\s+", " ").strip();
                String place = capture(COG_PLACE, card.substring(link.end()));
                if (title.isBlank() || !place.matches("(?i).*(?:^|,\\s*)India(?:\\s*/.*)?$")) continue;
                // Only the detail page carries a publication date. Do not invent one from the refresh.
                jobs.add(new Job(board.slug(), link.group(2), board.company(), title, place,
                        COGNIZANT + link.group(1), null, null, null));
            }
            if (index == 0 && (total.isEmpty() || jobs.isEmpty() && !total.equals("0"))) {
                System.getLogger("prephire.jobs").log(System.Logger.Level.WARNING,
                        "Cognizant India page: chars={0}, total={1}, job links={2}, places={3}, India jobs={4}",
                        html.length(), total, COG_LINK.matcher(html).results().count(),
                        COG_PLACE.matcher(html).results().count(), jobs.size());
                if (jobs.isEmpty()) throw new IOException("Missing Cognizant India results");
            }
            return new Page(total.isEmpty() ? jobs.size() + 1 : Integer.parseInt(total), jobs);
        });
    }

    Batch wipro(Board board) throws IOException, InterruptedException {
        String xml = new String(fetch.get("https://careers.wipro.com/sitemap.xml"), UTF_8);
        var links = WIPRO_LINK.matcher(xml);
        Map<String, Job> jobs = new LinkedHashMap<>();
        while (links.find()) {
            String id = links.group(3);
            String path;
            try {
                path = URLDecoder.decode(links.group(2).replace("&amp;", "&"), UTF_8);
            } catch (IllegalArgumentException invalid) {
                continue;
            }
            int split = path.indexOf('-', path.startsWith("Greater-") || path.startsWith("Gandhi-") ? 8 : 0);
            if (split <= 0) continue;
            String city = path.substring(0, split).replace('-', ' ');
            String title = path.substring(split + 1).replaceAll("[-\\s]+", " ").replaceAll("(?i)_net\\b", ".NET").strip();
            // Sitemap lastmod is an edit date, never a publication date.
            if (!title.isEmpty()) jobs.putIfAbsent(id, new Job(board.slug(), id, board.company(), title,
                    city + ", India", links.group(1).replace("&amp;", "&"), null, null, null));
        }
        if (jobs.isEmpty()) throw new IOException("No India job links in Wipro index");
        return new Batch(List.copyOf(jobs.values()), !xml.contains("</urlset>"));
    }

    String description(Job job) throws IOException, InterruptedException {
        if (job.summary() != null) {
            var info = job.summary();
            return (job.title() + "\n" + info.experience() + "\n" + info.skills()).strip();
        }
        if (job.description() != null) return plainText(job.description());
        String html = new String(fetch.get(job.url()), UTF_8);
        if (job.board().equals("cognizant")) return capture(COG_DESCRIPTION, html);
        if (job.board().equals("google")) {
            int start = html.indexOf("<h3>Minimum qualifications");
            int duties = html.indexOf("<h3>Responsibilities", start);
            int end = html.indexOf("</ul>", duties >= 0 ? duties : start);
            if (start >= 0 && end > start) return plainText(html.substring(start, end));
        } else if (Set.of("wipro", "ltm", "ltts").contains(job.board())) {
            String key = "itemprop=\"description\"";
            int first = html.indexOf(key);
            int start = html.indexOf('>', first);
            int end = html.indexOf("</span>", html.lastIndexOf(key));
            if (!job.board().equals("wipro") && start >= 0) {
                int blockEnd = html.indexOf("</div>", html.lastIndexOf(key));
                if (blockEnd > end && blockEnd - start < 24000) end = blockEnd;
            }
            if (first >= 0 && start >= 0 && end > start) return plainText(html.substring(start + 1, end));
        }
        return "";
    }
}
