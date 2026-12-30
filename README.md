# PrepHire · Interview practice and resume feedback

[Open PrepHire](https://ai-interviewer-dun-beta.vercel.app/) · [Local setup](#run-prephire) · [Resume matching](#resume-match) · [Storage options](#optional-postgresql-accounts-and-interview-reports)

PrepHire helps job seekers practise a mock interview, review feedback and build a study plan from their results. The Java 21 application uses Spring Boot and Maven. Choose local file storage or the optional PostgreSQL build.

## Try a session

1. Register a test account and sign in. Local and hosted accounts are separate.
2. Complete a mock interview. Review the feedback and open **Practice** to see a study checklist.
3. Compare a sample résumé with a job description in **Resume match**. The score estimates coverage of the listed requirements.

Use sample data for demos. Keep account files, private PDFs and database credentials outside Git.

## Run PrepHire

On Windows, double-click **Start-PrepHire.cmd** in this folder. Keep the window open while you use the app. Press Ctrl+C to stop it. The launcher checks for an existing server and runs Maven if the executable JAR is missing or incomplete.

Use Java 21 and Maven. Run these commands from the project root in PowerShell.

```powershell
Set-Location prephire-java
mvn clean package
java -jar target/prephire-1.0.0.jar
```

The app opens at http://127.0.0.1:8080/. Start it from the same directory each time so it finds your accounts and reports under `data`.

### Quick checks

From `prephire-java`, run the JavaScript checks using Node.js. The PowerShell checks require the built application and JDK 21.

```powershell
node checks/PracticeChecks.js
node checks/AnswerChecks.js
node checks/JobRoleChecks.js
node checks/JobLoadingChecks.js
.\checks\Run-ResumeChecks.ps1
.\checks\Run-JobChecks.ps1
```

If startup fails, check `java -version` and `mvn -version`. Both should use JDK 21. Stop any older instance on port 8080 before restarting.

## Placement practice

Open **Practice** after signing in. Choose a 7-day or 30-day checklist generated from the lowest topic scores in the latest scored interview. Older reports without topic data use a general plan. Checklist progress is saved per account and topic scores in this browser. Aptitude and Coding each have 12 exercises with explanations and a retry option. Coding covers Java, Python and SQL through snippet completion and output questions. No submitted code is executed.

Mock interviews can add up to two follow-up prompts based on answer coverage. Sample responses appear in the final review and saved PDF. Adapt the examples to your own work.

Open **Resume match** directly or from a job listing. Expand **Fresher eligibility check**, read the job description and review suggested rules before comparing CGPA, year and active backlogs. This local comparison cannot confirm eligibility. It does not convert percentages or infer unstated rules.

Run `node checks/PracticeChecks.js` from `prephire-java` to check the practice features.

## Interview feedback

After the last answer, expand a question to see the rubric points detected and what to try next. The lowest scores appear first. The PDF lists the feedback in question order. Scores estimate coverage using local rules. They cannot verify facts. No external AI service is required.

Run `node checks/AnswerChecks.js` from `prephire-java` to test the answer rubric.

## Job openings in India

On **Jobs**, type a **Job role** such as Java Developer, Data Analyst or QA. Results update as you type. Choose a suggested title with a click or use the arrow keys and Enter. Suggestions come from the matching openings already loaded. The role search recognizes common variants such as SDE and Software Engineer. It looks only at titles, so Java does not match JavaScript.

Narrow the results by **Company**, **Experience** and posting date. The counts on **All open jobs** and **Posted today** reflect the other filters. **Clear filters** restores the full feed.

Open **Find jobs for my skills** on the Jobs page. Type a list of skills or upload a selectable PDF. The PDF takes priority. PrepHire ranks filtered jobs by the number of distinct matching skills in their titles and short summaries, keeping newest first for ties. It shows the terms that matched and keeps other jobs visible. Select **Clear skills** to restore the default order. Matching does not check qualifications or eligibility. The PDF and extracted profile are not saved.


After signing in, open **Jobs → Browse all 112 companies**. The directory includes every interview-practice company and stays available while the feed loads. Search by company name or a short name such as CTS, TechM, L&T, LTM, LTIMindtree or LTTS. Company shortcuts keep your role, experience and date filters.

PrepHire checks 68 employers automatically, including 27 Greenhouse boards, 34 SmartRecruiters boards, Amazon, Google, Wipro, KPIT, Tech Mahindra, LTM and LTTS. The other 44 entries, including Cognizant India and Larsen & Toubro (L&T), open official career sites and do not add to the job counts. L&T, LTM and L&T Technology Services have separate entries.

The entry-level filter uses the advertised minimum experience of up to one year where available and estimates from titles elsewhere. Internship filtering uses titles. KPIT and Tech Mahindra provide short summaries, so paste the full requirements for a more complete résumé comparison. Tech Mahindra shows a selection of publicly displayed jobs. Use **Find on TechM** to locate the title and apply on the employer's website. Wipro titles and cities come from indexed links that may include closed vacancies. Confirm availability with each employer.

**Posted today** and **Posted on** use publication or release timestamps in India Standard Time, or the posting day displayed by the employer. **All open jobs** includes undated listings from KPIT, Tech Mahindra, Google and Wipro. Edit dates and the time PrepHire found a listing never count as posting dates. The feed does not archive closed postings.

**View & apply** opens the employer's listing. **Match resume** imports the public description for comparison in PrepHire. No résumé or account details are sent to the job boards.

The Jobs page requires internet access. It checks public boards when opened, shares results for up to 10 minutes and refreshes while the page is open. Manual refresh is limited to once per minute. If a source is unavailable or incomplete, the page names it and shows the results that loaded. The board list is in `JobFeed.java`, additional employer links are in `CAREER_SITES.json`, and the search parsers are in `IndiaCareers.java`. Paginated searches are limited to 50 pages per source per refresh.

Run `node checks/JobRoleChecks.js` from `prephire-java` to check role searches and suggestions. To test job parsing, dates, links and résumé matching without contacting employers, run `.\checks\Run-JobChecks.ps1` after building with JDK 21.

## Resume match

Open **Resume match** in the navigation bar. Paste your résumé text or upload an unlocked PDF with selectable text (up to 10 MB). If you have already chosen a company, role or PDF on the dashboard, opening **Resume match** carries your selections over. The 50 companies each have five practice roles.

- Without a job description or role, the score measures résumé completeness. Eight equally weighted checks cover contact details, sections, action verbs, measurable work and word count. For the 80-word check each word counts up to four times.
- With a role or job description, the score is the percentage of recognized skill requirements matched, rounded to the nearest whole number. The completeness checks are separate. Edit the practice skills or replace them with the actual job description.
- Repeated skills count once. Common aliases such as Postgres and PostgreSQL count as the same skill. An alternative such as “Java or Python” counts as one requirement. **Changes** shows preferred skills separately. If all recognized skills are preferred, the score is labeled accordingly.

Green highlights show matches and orange highlights show unmet scored requirements. The estimate uses a vocabulary and language rules that can miss skills or misread context. It does not verify experience, qualifications or an employer’s screening criteria. If no skills are recognized in a job description, the page asks for clearer requirements.

The score updates as you edit. Use **Copy resume text** before leaving. The original PDF stays unchanged. PrepHire does not save the draft or create an interview report for a résumé check.

To test the built application’s scoring from `prephire-java`, run `.\checks\Run-ResumeChecks.ps1` in PowerShell with JDK 21 on your path.

## Optional PostgreSQL accounts and interview reports

The standard build uses `data/users.json`. To use Spring Data JPA, start with a dedicated PostgreSQL database and a user with permission to create tables. Set `SPRING_DATASOURCE_URL` (for example `jdbc:postgresql://localhost:5432/prephire`), `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` in the local environment.

From `prephire-java`, build and run the database version.

```powershell
mvn -Ppostgres clean package
java -jar target/prephire-1.0.0.jar
```

This build creates `prephire_accounts` and imports existing local users on startup. Repeated imports preserve the existing account and report owner. A conflicting owner stops the import. New accounts go into PostgreSQL. The database build stores new PDF reports, scores and dates in `prephire_reports`. Opening a dashboard or history page copies that account's existing local reports into the database and leaves the original files in place. Repeated saves of the same attempt preserve the original report. Keep the database private and back it up. Use the PostgreSQL build for subsequent runs to access accounts created in that database.

Local builds keep sessions in server memory. The production Vercel build uses `-Ppostgres,shared-sessions` to share sign-ins across server instances and restarts. On first startup it creates `prephire_session` and `prephire_session_attributes` in the existing database. Users with an old in-memory session need to sign in once after the switch. If a session expires during a Jobs refresh, the page keeps the current results visible and offers a sign-in link.
