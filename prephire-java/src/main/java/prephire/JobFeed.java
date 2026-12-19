package prephire;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.net.*;
import java.net.http.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

@Service
final class JobFeed {
    static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final String API = "https://boards-api.greenhouse.io/v1/boards/";
    private static final Duration REFRESH_INTERVAL = Duration.ofMinutes(10);

    record Board(String slug, String company, String host) {
        Board(String slug, String company) {
            this(slug, company, "job-boards.greenhouse.io");
        }
        static Board smart(String slug, String company) {
            return new Board(slug, company, "jobs.smartrecruiters.com");
        }
        boolean smart() {
            return host.equals("jobs.smartrecruiters.com");
        }
    }
    private static final List<Board> BOARDS = List.of(
        new Board("cognizant", "Cognizant", "careers.cognizant.com"),
        Board.smart("ServiceNow", "ServiceNow"),
        Board.smart("phonepelimited", "PhonePe"),
        Board.smart("SWIGGY", "Swiggy"),
        Board.smart("T-SystemsICTIndiaPvtLtd1", "T-Systems India"),
        Board.smart("WNSGlobalServices144", "WNS Global Services"),
        Board.smart("Visa", "Visa"),
        Board.smart("NCS3", "NCS"),
        Board.smart("Avaloq1", "Avaloq"),
        Board.smart("AbbVie", "AbbVie"),
        Board.smart("Konecranes", "Konecranes"),
        Board.smart("Rotork1", "Rotork"),
        new Board("kpit", "KPIT", "talentojo.kpit.com"),
        new Board("techm", "Tech Mahindra", "careers.techmahindra.com"),
        new Board("ltm", "LTM (LTIMindtree)", "careers.ltm.com"),
        new Board("ltts", "LTTS (L&T Technology Services)", "jobs.ltts.com"),
        new Board("amazon", "Amazon", "www.amazon.jobs"),
        new Board("google", "Google", "www.google.com"),
        new Board("wipro", "Wipro", "careers.wipro.com"),
        new Board("twilio", "Twilio"),
        new Board("zscaler", "Zscaler"),
        new Board("newrelic", "New Relic"),
        new Board("okta", "Okta", "www.okta.com"),
        new Board("mongodb", "MongoDB", "www.mongodb.com"),
        new Board("superapp", "SuperApp"),
        new Board("aidashinc", "AiDASH"),
        new Board("anaplan", "Anaplan"),
        new Board("stripe", "Stripe", "stripe.com"),
        new Board("instawork", "Instawork"),
        new Board("rubrik", "Rubrik", "www.rubrik.com"),
        new Board("yext", "Yext"),
        new Board("netskope", "Netskope", "www.netskope.com"),
        new Board("hackerrank", "HackerRank"),
        new Board("airbnb", "Airbnb", "careers.airbnb.com"),
        new Board("samsara", "Samsara", "www.samsara.com"),
        new Board("databricks", "Databricks", "databricks.com"),
        new Board("elastic", "Elastic", "jobs.elastic.co"),
        new Board("skildai-careers", "Skild AI"),
        new Board("coinbase", "Coinbase", "www.coinbase.com"),
        new Board("duolingo", "Duolingo", "careers.duolingo.com"),
        new Board("purestorage", "Everpure"),
        new Board("fivetran", "Fivetran", "www.fivetran.com"),
        new Board("toast", "Toast", "careers.toasttab.com"),
        new Board("tide", "Tide"),
        new Board("gitlab", "GitLab"),
        new Board("celonis", "Celonis"),
        Board.smart("Freshworks", "Freshworks"),
        Board.smart("BoschGroup", "Bosch Group"),
        Board.smart("WesternDigital", "Western Digital"),
        Board.smart("SopraSteria1", "Sopra Steria"),
        Board.smart("Continental", "Continental"),
        Board.smart("Experian", "Experian"),
        Board.smart("NECSWS", "NEC Software Solutions"),
        Board.smart("NielsenIQ", "NielsenIQ"),
        Board.smart("SyngentaGroup", "Syngenta Group"),
        Board.smart("EgisGroup", "Egis Group"),
        Board.smart("AECOM2", "AECOM"),
        Board.smart("ASSYSTEM", "Assystem"),
        Board.smart("Sutherland", "Sutherland"),
        Board.smart("HitachiSolutions", "Hitachi Solutions"),
        Board.smart("Endava", "Endava"),
        Board.smart("Version1", "Version 1"),
        Board.smart("Ubisoft2", "Ubisoft"),
        Board.smart("Eurofins", "Eurofins"),
        Board.smart("Nagarro1", "Nagarro"),
        Board.smart("InformaGroupPlc", "Informa"),
        Board.smart("Ramboll3", "Ramboll"),
        Board.smart("EnviriCorporation", "Enviri"),
        Board.smart("HuskPowerSystems", "Husk Power Systems")
    );

    record Employer(String name, String board, String site) {}

    // The directory remains available even when a board is empty or offline.
    static List<Employer> employers() {
        var directory = new TreeMap<String, Employer>(String.CASE_INSENSITIVE_ORDER);
        Questions.resource("CAREER_SITES").properties().forEach(entry -> {
            String name = entry.getKey();
            directory.put(name, new Employer(name, "", entry.getValue().asText()));
        });
        for (var board : BOARDS) {
            var existing = directory.get(board.company());
            String url = existing != null ? existing.site() : board.smart()
                    ? "https://careers.smartrecruiters.com/" + board.slug() : "";
            directory.put(board.company(), new Employer(board.company(), board.slug(), url));
        }
        return List.copyOf(directory.values());
    }

    record Summary(String experience, String skills) {}
    // Amazon IDs can contain letters and Google IDs exceed JavaScript's exact integer range.
    record Job(String board, String id, String company, String title, String location, String url,
               Instant published, LocalDate posted, Instant deadline, @JsonIgnore String description,
               @JsonInclude(JsonInclude.Include.NON_NULL) Summary summary,
               @JsonInclude(JsonInclude.Include.NON_EMPTY) List<String> skills) {
        Job(String board, String id, String company, String title, String location, String url,
            Instant published, LocalDate posted, Instant deadline, String description, Summary summary) {
            this(board, id, company, title, location, url, published, posted, deadline, description, summary,
                    ResumeSkills.names(title + " " + (summary == null ? "" : summary.skills()), false));
        }

        Job(String board, String id, String company, String title, String location, String url,
            Instant published, LocalDate posted, Instant deadline) {
            this(board, id, company, title, location, url, published, posted, deadline, null, null);
        }
    }
    record Batch(List<Job> jobs, boolean partial) {}
    record Listings(List<Job> jobs, LocalDate today, Instant checkedAt, int sources,
                    int pending, List<String> unavailable) {}

    static final Pattern LOCATION = Pattern.compile(
        "(?i)\\b(?:India|Bangalore|Bengaluru|Hyderabad|Gurugram|Gurgaon|Mumbai|Pune|Chennai|Noida|Kolkata"
        + "|Delhi|Ahmedabad|Mohali|Kochi|Coimbatore|Navi Mumbai|Chandigarh|Jaipur|Mysore|Mysuru|Indore"
        + "|Bhubaneswar|Thiruvananthapuram|Trivandrum|Visakhapatnam|Karnataka|Telangana|Maharashtra"
        + "|Tamil Nadu|Gujarat|Uttar Pradesh|Haryana|Andhra Pradesh|Kerala|West Bengal)\\b|,\\s*IND\\b");

    private final HttpClient http = createClient();
    private final ExecutorService pool = Executors.newFixedThreadPool(5, Thread.ofVirtual().factory());
    private final ExecutorService pages = Executors.newFixedThreadPool(4, Thread.ofVirtual().factory());
    private final IndiaCareers careers = new IndiaCareers(this::page, pages);
    private final Map<Board, CompletableFuture<Batch>> feeds = new LinkedHashMap<>();
    private final Map<String, List<Job>> lastListings = new HashMap<>();
    private Instant checkedAt;

    private static HttpClient createClient() {
        var builder = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6));
        String proxy = System.getenv("HTTPS_PROXY");
        if (proxy != null && !proxy.isBlank() && System.getProperty("https.proxyHost") == null) {
            try {
                URI uri = URI.create(proxy);
                if ("http".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null)
                    builder.proxy(ProxySelector.of(new InetSocketAddress(uri.getHost(), uri.getPort() < 0 ? 80 : uri.getPort())));
            } catch (IllegalArgumentException ignored) {
                // Leave the JVM's default proxy selection in place.
            }
        }
        return builder.build();
    }

    @PreDestroy void close() {
        pool.shutdownNow();
        pages.shutdownNow();
        http.shutdownNow();
    }

    private HttpResponse<byte[]> download(HttpRequest request) throws IOException, InterruptedException {
        var reader = HttpResponse.BodyHandlers.ofByteArray();
        try {
            var response = http.send(request, reader);
            if (response.statusCode() < 500) return response;
        } catch (IOException unavailable) {
            // Retry a transport failure once. Never retry rejected requests or rate limits.
        }
        Thread.sleep(800);
        return http.send(request, reader);
    }

    private byte[] page(String url) throws IOException, InterruptedException {
        var builder = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15)).GET();
        if (url.startsWith("https://careers.cognizant.com/india-en/jobs/")) {
            builder.header("Accept", "text/html").header("Accept-Language", "en-IN,en;q=0.9")
                    .header("User-Agent", "PrepHire/1.0 (India job listings)");
        }
        var req = builder.build();
        var response = download(req);
        // Wipro redirects numeric job links to a localized version of the same posting.
        if (url.startsWith("https://careers.wipro.com/job/") &&
                (response.statusCode() == 301 || response.statusCode() == 302)) {
            String location = response.headers().firstValue("Location").orElse("");
            try {
                URI next = req.uri().resolve(location.replace(" ", "%20"));
                if ("https".equals(next.getScheme()) && "careers.wipro.com".equals(next.getRawAuthority())
                        && next.getPath().matches("/job/[^/]+-IND(?:-[^/]*)?/\\d+-en_US/"))
                    response = download(HttpRequest.newBuilder(next).timeout(Duration.ofSeconds(15)).GET().build());
            } catch (IllegalArgumentException invalid) {
                throw new IOException("Invalid posting redirect", invalid);
            }
        }
        if (response.statusCode() != 200) throw new IOException("Job board returned " + response.statusCode());
        return response.body();
    }

    private JsonNode request(String path) throws IOException, InterruptedException {
        JsonNode body = Questions.JSON.readTree(page(API + path));
        if (body == null || !body.isObject()) throw new IOException("Unreadable posting data");
        return body;
    }

    static Instant timestamp(JsonNode value) {
        try {
            return OffsetDateTime.parse(value.asText("")).toInstant();
        } catch (DateTimeException invalid) {
            return null;
        }
    }

    static List<Job> readBoard(Board board, JsonNode response, Instant now) {
        if (!response.path("jobs").isArray()) throw new IllegalArgumentException("Missing jobs");
        var distinct = new LinkedHashMap<String, Job>();
        for (JsonNode row : response.path("jobs")) {
            Job job = parseJob(board, row, now);
            if (job != null) distinct.putIfAbsent(job.id(), job);
        }
        return List.copyOf(distinct.values());
    }

    private static Job parseJob(Board board, JsonNode row, Instant now) {
        long id = row.path("id").asLong();
        String title = row.path("title").asText("").strip().replaceAll("\\s+", " ");
        String location = row.path("location").path("name").asText("").strip();
        if (id <= 0 || title.isEmpty() || row.path("internal_job_id").isNull()
                || !LOCATION.matcher(location).find()) return null;
        String url = row.path("absolute_url").asText("");
        try {
            URI link = URI.create(url);
            if (!"https".equalsIgnoreCase(link.getScheme()) || link.getUserInfo() != null
                    || link.getPort() != -1 || !board.host().equalsIgnoreCase(link.getHost())) return null;
        } catch (IllegalArgumentException invalid) {
            return null;
        }
        // Edits to a posting must never make it count as newly posted.
        Instant published = timestamp(row.path("first_published"));
        Instant deadline = timestamp(row.path("application_deadline"));
        if ((published != null && published.isAfter(now)) || (deadline != null && !deadline.isAfter(now))) return null;
        location = String.join("; ", new LinkedHashSet<>(Arrays.asList(location.split("\\s*;\\s*"))));
        return new Job(board.slug(), Long.toString(id), board.company(), title, location, url, published,
                published == null ? null : published.atZone(INDIA).toLocalDate(), deadline);
    }

    private Batch load(Board board) {
        try {
            if (board.smart()) return careers.smart(board);
            return switch (board.slug()) {
                case "cognizant" -> careers.cognizant(board);
                case "kpit" -> careers.kpit(board);
                case "techm" -> careers.techMahindra(board);
                case "ltm", "ltts" -> careers.indiaSearch(board);
                case "amazon" -> careers.amazon(board);
                case "google" -> careers.google(board);
                case "wipro" -> careers.wipro(board);
                default -> new Batch(readBoard(board, request(board.slug() + "/jobs"), Instant.now()), false);
            };
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
            throw new CompletionException(stopped);
        } catch (IOException error) {
            throw new CompletionException(error);
        }
    }

    // All signed-in visitors share one refresh. Return completed boards while the rest load.
    synchronized Listings current(boolean refresh, String snapshot, Set<String> seen) {
        Instant now = Instant.now();
        LocalDate today = now.atZone(INDIA).toLocalDate();
        if (checkedAt == null || (feeds.values().stream().allMatch(CompletableFuture::isDone)
                && (!today.equals(checkedAt.atZone(INDIA).toLocalDate())
                || !now.isBefore(checkedAt.plus(refresh ? Duration.ofMinutes(1) : REFRESH_INTERVAL))))) {
            checkedAt = now;
            for (var board : BOARDS) {
                var previous = feeds.get(board);
                if (previous != null && !previous.isCompletedExceptionally())
                    lastListings.put(board.slug(), previous.join().jobs());
                feeds.put(board, CompletableFuture.supplyAsync(() -> load(board), pool));
            }
        }
        var jobs = new ArrayList<Job>();
        var unavailable = new ArrayList<String>();
        int pending = 0;
        for (var item : feeds.entrySet()) {
            var future = item.getValue();
            if (!future.isDone()) pending++;
            else if (future.isCompletedExceptionally()) unavailable.add(item.getKey().company());
            else {
                var batch = future.join();
                if (batch.partial()) unavailable.add(item.getKey().company());
                // A polling browser already has these boards for this refresh.
                if (!checkedAt.toString().equals(snapshot) || !seen.contains(item.getKey().slug()))
                    jobs.addAll(batch.jobs());
            }
        }
        jobs.removeIf(job -> job.deadline() != null && !job.deadline().isAfter(now));
        jobs.sort(Comparator.comparing(Job::posted, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(Job::published, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(Job::company).thenComparing(Job::title));
        return new Listings(jobs, today, checkedAt, BOARDS.size(), pending, unavailable);
    }

    record Posting(Job listing, String description) {}

    // Only fetch a URL obtained from a known board. Keep the previous list usable during refresh.
    private synchronized Job findListing(Board board, String id) {
        var current = feeds.get(board);
        var jobs = current != null && current.isDone() && !current.isCompletedExceptionally()
                ? current.join().jobs() : lastListings.getOrDefault(board.slug(), List.of());
        return jobs.stream().filter(job -> job.id().equals(id)).findFirst().orElse(null);
    }

    Posting posting(String slug, String id) throws IOException, InterruptedException {
        Board board = BOARDS.stream().filter(b -> b.slug().equals(slug)).findFirst().orElse(null);
        if (board == null || !id.matches("[A-Za-z0-9]{1,32}")) return null;
        if (board.smart() || Set.of("cognizant", "amazon", "google", "wipro", "kpit", "techm", "ltm", "ltts").contains(slug)) {
            Job job = findListing(board, id);
            if (job == null) return null;
            try {
                return new Posting(job, board.smart() ? careers.smartDescription(job) : careers.description(job));
            } catch (IOException unavailable) {
                return new Posting(job, "");
            }
        }
        // Recheck the individual listing, including when the main list is refreshing.
        if (!id.matches("[1-9][0-9]{0,17}")) return null;
        JsonNode row = request(board.slug() + "/jobs/" + id);
        Job job = parseJob(board, row, Instant.now());
        if (job == null || !job.id().equals(id)) return null;
        return new Posting(job, plainText(row.path("content").asText("")));
    }

    static String plainText(String html) {
        String text = HtmlUtils.htmlUnescape(html)
                .replaceAll("(?i)</?(?:br|li|p|div|h[1-6]|ul|ol|tr)\\b[^>]*>", "\n")
                .replaceAll("<[^>]+>", "");
        return HtmlUtils.htmlUnescape(text).replace('\u00a0', ' ').replaceAll("\\h+", " ")
                .replaceAll(" *[\\r\\n]+ *", "\n").strip();
    }
}
