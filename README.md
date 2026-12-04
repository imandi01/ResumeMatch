# 📄 ResumeMatch: Resume vs. Job Skills Matcher

A web app that compares your resume with a job description and shows how well your skills line up:
a match score, the skills you share with the job, the ones you're missing, and the extras you bring.

Built with a **Java 21 / Spring Boot** REST API and a plain **HTML, CSS and JavaScript** front end. No database, no ML. It runs locally.

## Features

- **Upload your resume or the job post** as a PDF, Word (.docx) or text file: use the button or drag it onto the box.
- **Required vs. nice-to-have.** Reads the job's sections ("Requirements", "Nice to have", "Preferred qualifications", "...is a plus"). Missing a nice-to-have skill costs half as much as missing a required one, and the score shows both separately.
- **Related skills count.** PostgreSQL on your resume covers **SQL**, Django covers **Python**, Express.js covers Node.js and JavaScript. Matches found this way are labeled "via PostgreSQL".
- **Whole-word skill matching.** "Java" doesn't match "JavaScript", and "Git" doesn't match "digital".
- **Aliases.** `NodeJS`, `node.js` and `Node` all count as **Node.js**; `k8s` counts as **Kubernetes**; `Postgres` counts as **PostgreSQL**.
- **Almost 90 skills** across languages, frameworks, databases, cloud/DevOps, ML and soft skills, kept in an editable text file.
- **Clear results:** a color-coded score ring, required and nice-to-have progress bars, and color-coded pills for matched, missing and extra skills, with missing required skills listed first.
- **Quality of life:** "Try an example" button, <kbd>Ctrl</kbd>/<kbd>⌘</kbd>+<kbd>Enter</kbd> to analyze, copy the missing skills, error messages on the page instead of pop-ups.

## Run it

Requires Java 21 or newer. Maven is not needed; the wrapper downloads it.

```bash
./mvnw spring-boot:run
```

Then open <http://localhost:8080>.

Run the tests:

```bash
./mvnw test
```

## Customize the skill list

Edit [`src/main/resources/skills.txt`](src/main/resources/skills.txt). Each line is a skill name, optionally followed by aliases:

```text
Kubernetes: k8s
Node.js: nodejs, node
Machine Learning: ml
```

Add `=> Other, Skills` to say a skill also covers others, for example `PostgreSQL: postgres => SQL`.
These rules chain (Express.js → Node.js → JavaScript), and only apply to the resume.

Matching ignores case, and a space in a name also matches a hyphen (`machine learning` matches `machine-learning`).
Avoid aliases that are everyday words (like `rest`, `go` or `spring`): they cause false matches.

To use a file outside the project, start the app with:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--resumematch.skills-file=file:/path/to/skills.txt
```

## API

### `POST /api/match`

```json
{ "resumeText": "Java, Spring Boot, SQL", "jobText": "Java, SQL, Docker" }
```

Response:

```json
{
  "matchPercent": 67,
  "skillsInBoth": ["Java", "SQL"],
  "skillsMissing": ["Docker"],
  "skillsExtra": ["Spring Boot"],
  "niceToHave": [],
  "coveredBy": {},
  "required": { "matched": 2, "total": 3 },
  "optional": { "matched": 0, "total": 0 }
}
```

Response fields:

| Field | Meaning |
| --- | --- |
| `matchPercent` | Weighted share of the job's skills the resume covers. Nice-to-have skills count half. |
| `skillsInBoth` | Job skills the resume covers, directly or through a related skill |
| `skillsMissing` | Job skills the resume doesn't cover |
| `skillsExtra` | Resume skills the job doesn't mention |
| `niceToHave` | Job skills that only appear in a nice-to-have part of the job |
| `coveredBy` | For skills covered through a related skill, which one (e.g. `"SQL": "PostgreSQL"`) |
| `required`, `optional` | `{ "matched": n, "total": n }` for required and nice-to-have skills |

Blank text, or text over 50,000 characters, returns `400` with `{ "error": "..." }`.

### `POST /api/extract`

Multipart upload with a `file` field (PDF, .docx, .txt; max 5 MB). Returns `{ "text": "...", "truncated": false }`,
or `400` with `{ "error": "..." }` for unsupported, broken, password-protected or image-only files.

### `GET /api/skills`

Returns the list of skill names the matcher checks.

## Project layout

```text
src/main/java/com/example/resumematch/
  MatchController.java   REST endpoints and input checks
  SkillMatcher.java      compares resume and job skills, applies related-skill rules and weighting
  JobSections.java       splits a job post into required and nice-to-have parts
  TextExtractor.java     reads text from PDF, .docx and .txt uploads
  SkillCatalog.java      loads skills.txt
  Skill.java             one skill and its whole-word pattern
src/main/resources/
  skills.txt             the skill list
  static/                the web page (index.html, style.css, script.js)
```

## Tech stack

Java 21 · Spring Boot 4 (Spring Web MVC) · Apache PDFBox · Jackson · Maven · HTML · CSS · vanilla JavaScript · GitHub Actions
