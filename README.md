# Fulcrum

Fulcrum is a local Spring Boot science learning platform. Teachers build apparatus, write lessons and publish courses. Students enroll, run private copies of the published simulations and record their progress. The original fifteen Java experiments remain available at `/experiments`.

## Run

Use Java 17 or newer, Maven, and a reachable MongoDB server. In the project directory, set `MONGODB_URL` in `.env` or in the server process environment. Include a database name in the connection string to select it. The default database name is `fulcrum`. An example for a local MongoDB server is `MONGODB_URL=mongodb://127.0.0.1:27017/fulcrum`. The environment variable takes precedence over the file.

```powershell
mvn package
java -jar target/fulcrum-2.0.0.jar
```

Open [Fulcrum](http://127.0.0.1:8080/). To select another port use `--server.port=8081`. The application binds to loopback for local use. Stop the server with Ctrl+C. The first build resolves Maven dependencies. Running the packaged app requires Java and MongoDB. Public apparatus and the legacy library also work before the database is configured.

## Teach and learn

- Register as a teacher and open **Teacher studio**. Create a course, add a lesson, then use **Create experiment** at the bottom of its writing page.
- Click or drag an object from the library. Drag its body to move it. The square handle resizes supported objects and the round handle rotates them. The inspector also accepts precise values. Select overlapping objects from **Layers and objects**.
- For circuits, choose **Connect terminals** and click the two component terminals. Wires can also be edited in the inspector. Set student-adjustable properties there and configure gravity and switch permissions under **Workspace and student controls**.
- Use **Play** to run a copy of the design, **Reset** to return to its starting arrangement, and **Preview** to try the student controls. Save a named simulation draft.
- Create a course, select its cover illustration and level, then add and order lessons. Write freely in the lesson page. The Insert menu adds headings, lists, web links and collapsible sections.
- **Publish course** takes a snapshot of the course and its attached simulations. Future draft edits become visible after republishing. The playground can also attach and publish a saved setup to an existing lesson.
- In a separate browser profile, register as a student, join a published course and complete its lessons. Student settings affect only the current viewing session. Teachers can view the enrollment roster from the course editor.

## Lesson experiments and sharing

Choose **Create experiment** or **Edit experiment** below the lesson text. Drag apparatus onto the bench or enter precise coordinates in the inspector. **Fix position during playback** anchors a block, sphere, cart or weight. **Save to lesson** attaches the arrangement to the draft. **Publish course and share** publishes the course and gives you a link to that specific lesson. Students opening the link can sign in, join and run their own copy.

For students on other devices, serve the application through an HTTPS reverse proxy that preserves the public Host header and set the Spring property `fulcrum.public-origin` to that exact origin, for example `--fulcrum.public-origin=https://science.example.edu`. The default preview is loopback-only.

## Java architecture

Spring Boot MVC serves the HTML, frontend assets, legacy experiments and JSON API from one executable Maven JAR. Java owns account authentication, role and ownership checks, database access, schema validation, course publication and simulation mathematics. TeaVM compiles the Java solvers for local execution in the browser. Browser modules handle canvas drawing, authoring gestures, forms and navigation. No Node server or frontend package install is needed.

- `studio.kinetic.Platform`, `Content` and `Database` implement the API, validation and MongoDB persistence. MongoDB collections are prefixed with `fl_`. Courses embed ordered lessons and a published snapshot. Enrollments hold completed lesson IDs. Draft writes check a revision number.
- New accounts store a normalized email lookup hash. Existing accounts switch to the hashed lookup after successful sign-in. Display names and teaching content remain available to authorized readers.
- Passwords use salted PBKDF2-HMAC-SHA256. Sessions use random opaque tokens in HttpOnly, SameSite cookies, with hashed tokens and expiration stored in MongoDB. Account roles come from the server.
- `studio.kinetic.playground` contains the fixed-step mechanics, nodal DC circuit solver and ray optics model. The mechanics bench uses translational contacts and fixed object orientations, ideal pendulums, linear springs and an ideal Atwood pulley. The DC model includes internal battery resistance, a piecewise-linear LED and resistive loads. Optics uses reflection, a paraxial thin lens and Snell refraction through triangular prisms.
- `src/main/resources/platform/apparatus.json` defines object types, fields and ranges used by both the inspector and the Java validator. `studio.kinetic.simulations` contains the original experiments.

Run `mvn test` for model validation regression tests.

## Host on Render

1. Push the project source, Dockerfile, and .dockerignore to your Git repository. Keep .env and local databases private.
2. Create a Render Web Service from that repository and choose the Docker runtime. Use the project root as the service root.
3. Set MONGODB_URL in the service environment to your MongoDB Atlas connection string. Rotate any password previously shared in chat before publishing.
4. From the Render service's Connect menu, copy the Outbound IP ranges into the Atlas project's IP access list.
5. Deploy and open the HTTPS service URL. The Docker image binds to all interfaces and the app uses Render's PORT and RENDER_EXTERNAL_URL. For a custom domain set FULCRUM_PUBLIC_ORIGIN to its full HTTPS origin without a trailing slash.

See [Render web services](https://render.com/docs/web-services) and [Render outbound addresses](https://render.com/docs/outbound-ip-addresses).

