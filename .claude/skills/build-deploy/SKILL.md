---
name: build-deploy
description: >-
  Build, simulate, and deploy Team 10686's WPILib 2027 Java swerve code to the
  Systemcore, and fix the common errors (Java 25/JAVA_HOME not found, compile errors
  from the 2027 API changes, GradleRIO or vendordep downloads failing, can't find the
  Systemcore, no robot code after deploy). Use whenever someone wants to build, compile,
  check the code, deploy, push code to the robot, run the simulator, or reports that
  the build or deploy failed.
---

# Build and deploy

Project facts (check them against the files, because alpha versions move fast):
- WPILib **2027 alpha 7**: GradleRIO `2027.0.0-alpha-7`, project year `2027_alpha7`,
  **Java 25**, command-based (Commands v2).
- The robot controller is a **Systemcore**, not a roboRIO. roboRIO tools, guides, and
  images don't apply, and this software can't run on a roboRIO.
- Team number **10686**, read from `.wpilib/wpilib_preferences.json`. Don't change it.
- Vendor libraries are in `vendordeps/`: YAGSL, YAMS, PathPlannerLib, REVLib,
  Phoenix 6, AdvantageKit, and Commands V2.
- Systemcore addresses:

  | Connection | Address |
  |---|---|
  | Hostname and web dashboard | `robot.local` (`http://robot.local`) |
  | Robot radio (VH-109 firmware 2.0.0 or newer) | `10.106.86.2` |
  | USB on Windows | `172.26.0.1` (image 9 or older: `172.28.0.1`) |
  | USB on Mac/Linux | `172.27.0.1` (image 9 or older: `172.29.0.1`) |
  | Systemcore's own Wi-Fi (`SYSTEMCORE`) | `172.30.0.1` |
  | Direct Ethernet, or anything else | The IP shown on the Systemcore's screen |

  The WPILib docs and the SystemcoreTesting README disagree on the USB addresses. If
  one fails, try the other pair.

## How to talk while doing this

The student may never have used a terminal. Say what each command does before
running it ("`build` checks the code compiles, without touching the robot";
"`deploy` builds and then copies the code onto the robot"). When something fails,
find the **first** real error, quote the file and line, and explain it in one or
two sentences before fixing it. Don't paste a wall of Gradle output.

## Commands

Run from the repo root. In Bash (Linux, macOS, or Windows Git Bash), use
`bash ./gradlew`: the wrapper isn't marked executable in this repo, and Bash
can run it without changing permissions. In PowerShell or cmd, use
`.\gradlew.bat` with the same task, for example `.\gradlew.bat build`.

A laptop that has never built this code needs WPILib `2027_alpha7` installed and
internet for dependency downloads. A wrapper command that starts successfully is
not proof of a passing robot build.

| Goal | Command |
|---|---|
| Check the code compiles | `bash ./gradlew build` |
| Same, with no internet (competition) | `bash ./gradlew build --offline` |
| Deploy to the robot | `bash ./gradlew deploy` |
| Deploy with no internet | `bash ./gradlew deploy --offline` |
| Run the simulator (opens a GUI) | `bash ./gradlew simulateJava` |
| Delete old build output | `bash ./gradlew clean` |

The WPILib menu in the **2027_alpha7 WPILib VS Code** (**Build Robot Code**, **Deploy
Robot Code**, **Simulate Robot Code**) runs the same tasks. Students can use either.
Don't use VS Code's debug-view Run button to get code onto the robot: it runs locally.

## Before every deploy

Deploying changes what a real, heavy, fast machine does. A swerve robot can move
in any direction the moment it is enabled. Every time:

1. **Commit first.** `git status` should be clean, so the team knows exactly
   which code is on the robot. If there are changes, commit them, even with a
   message like `Try drive ramp rate 0.15 for testing` (see `git-workflow`). Tell
   the student the commit's short ID (`git rev-parse --short HEAD`) and branch so
   they can note it.
2. Build first: `bash ./gradlew build` must pass (use `--offline` at an event).
3. Connect to the intended robot: robot radio, USB, or Ethernet. Confirm its
   identity; don't rely only on an address.
4. **Stop for explicit approval before every deploy, including rollback.** Name
   the robot and commit. Ask the person at the robot to confirm it is disabled,
   people are clear of moving parts, it is safely supported or in an appropriate
   test area, and an operator is at the Driver Station ready to disable/e-stop.
   A request to build or troubleshoot is not permission to deploy.
5. Only after confirmation, run `bash ./gradlew deploy` (or add `--offline`).
   **Never power off the robot during a deploy:** it can corrupt the Systemcore's
   filesystem and force a re-image. Do not enable the robot remotely. Report whether
   deployment actually succeeded.

Two things to know about what gets deployed:
- The deployed jar includes a copy of `src/` (`backup/src` inside the jar), so the
  code on the robot can be recovered if a laptop is lost.
- `deleteOldFiles` is `false` in `build.gradle`, so files in `/home/systemcore/deploy`
  stay there after they're deleted or renamed in `src/main/deploy`. Keep this in mind
  if a renamed auto or path seems to come back.

## Fixing common problems

### Java not found / JAVA_HOME errors

The WPILib 2027 installer ships its own Java 25. Point Gradle at it for this terminal:

- Windows (Git Bash): `export JAVA_HOME="/c/Users/Public/wpilib/2027_alpha7/jdk"`
- Linux: `export JAVA_HOME="$HOME/.local/share/wpilib/2027_alpha7/jdk"`
- Mac: `export JAVA_HOME="$HOME/.wpilib/2027_alpha7/jdk"`

If that folder doesn't exist, WPILib `2027_alpha7` isn't installed on this laptop.
A 2026 install doesn't count. Send them to the WPILib install docs; don't install
some other JDK.

### "Plugin org.wpilib.GradleRIO was not found"

`settings.gradle` looks for GradleRIO inside the `2027_alpha7` WPILib folder, so this
usually means that version isn't installed. Check that these all name the same alpha,
but don't change them to make the error go away:
- the installed WPILib folder
- `wpilibYear` in `settings.gradle`
- the GradleRIO version in `build.gradle`
- `projectYear` in `.wpilib/wpilib_preferences.json`

### Compile errors

Read the first `error:` line: `File.java:LINE: error: message`. Common ones here:
- `cannot find symbol`: a typo, a missing `import`, or a constant that was
  renamed or deleted in `Constants.java`.
- `package edu.wpi.first... does not exist`: code copied from an older project.
  2027 moved WPILib to `org.wpilib`, so find the new package.
- `method does not override or implement a method from a supertype` on `robotInit`:
  2027 removed `robotInit()`. Move its code into the `Robot()` constructor.
- Old enum or constant spellings (`Alliance.Red`): 2027 uses ALL_CAPS (`Alliance.RED`).
- `DriverStation` not found: it was split, mainly into `MatchState` and `RobotState`.
- `';' expected` / `class, interface, enum, or record expected`: a missing
  semicolon or an extra or missing `}`.
- Leftover `<<<<<<<` / `=======` / `>>>>>>>` lines from a merge: see
  "Resolving conflicts" in `merge-pr`.

Fix the first error, rebuild, and repeat. Later errors are often caused by the
first one. Examples online are often for an older alpha or season, so check an API
exists in this version before copying it.

### "Could not resolve" / download errors

Gradle needs internet the first time to download WPILib and vendor pieces, and again
after any vendordep change. After one successful online build they're cached, and
`--offline` works. Deploying doesn't download anything, but it does build first.

- Online: run `bash ./gradlew build` again; it's often just a flaky network.
- At competition with no internet: use `--offline`. If that fails too, this
  laptop has never built this version online, so use a laptop that has.
- Don't edit `vendordeps/*.json` or the GradleRIO version in `build.gradle` to
  "fix" this. Changing versions is a team decision, and alpha versions must work
  together and match the Systemcore image.

### Can't find the Systemcore (deploy fails to connect)

1. Is the robot on, and has it finished booting? Check the Systemcore's screen.
2. Is the laptop on the robot's network? Check the Wi-Fi name, or plug in USB.
3. `ping robot.local`, then `ping 10.106.86.2` (radio) or the USB address above.
4. If the IP works but `robot.local` doesn't, the laptop can't resolve `.local` names.
   Disconnect from other networks. Disable other adapters properly; airplane mode
   doesn't count. Also turn off any VPN or proxy.
5. If the radio address fails, the radio may be older than VH-109 firmware 2.0.0. Use
   the IP on the Systemcore's screen. If the Driver Station won't connect, type that IP
   into its team number box.
6. Check the laptop's adapter is set to automatic (DHCP), and allow Java through the
   firewall on Windows.
7. Try USB directly to the Systemcore, then open `http://robot.local` to see its
   addresses and team number. Changing the team number there needs a team member's OK.

### Deployed, but no robot code or the code crashes

Open **WPILib: Start RioLog** in VS Code (2027 shows it in the Output panel) or look
at the Driver Station's messages, and find the first exception (`Exception in thread`,
`Unhandled exception`). Common causes:
- A file is missing from the deploy folder. `SwerveParser` and PathPlanner load JSON
  from `src/main/deploy`, so check the path in the code matches the real folder.
- A bad JSON file: read the file and line the parser names.
- A CAN ID in `src/main/deploy/swerve/` doesn't match a real device. Check SPARK MAXes
  with REV Hardware Client, and the CANcoders and Pigeon 2 with Phoenix Tuner X.
- `AutoBuilder` was used before it was configured (`SwerveMechanism.setupPathPlanner()`
  must run before `AutoOpMode` builds the chooser), or a mechanism was used before it
  was created as a field on `Robot`.
- The Systemcore image, WPILib, and vendor versions don't match. Check the
  SystemcoreTesting compatibility table first. Re-imaging the Systemcore or updating
  device firmware requires separate explicit approval and a qualified team member
  present; don't do either automatically while troubleshooting.

Use the 2027 **FIRST Driver Station**. The NI Driver Station may still connect, but it
doesn't have the newer features.

## Simulation

`bash ./gradlew simulateJava` opens the sim GUI. Good for checking that commands are
bound to the right buttons and autos run in the right order. Connecting the real
Driver Station to simulation isn't supported yet, so use the sim GUI's own DS controls.
Swerve motion in sim is not real-world proof, so a PR that was only simulated should
say "sim-only" under "How was it tested?".
