---
name: robot-code
description: >-
  How Team 10686's 2027 swerve Java code is organized and the conventions to follow
  when changing it. Covers the WPILib 2027 API changes, YAGSL/YAMS swerve configuration
  in JSON, PathPlanner autos, Constants, OpModes and controller bindings, and the
  safety-sensitive values (CAN IDs, encoder offsets, current limits, inversion) that
  need a human's OK. Use whenever writing or changing robot code, adding a command,
  auto, mechanism, OpMode, or button binding, tuning swerve, or when someone asks how the code
  works or where something lives.
---

# Robot code conventions

WPILib 2027 alpha Java on a **Systemcore**, using **Commands v3** and **OpModes**. The
drivetrain uses SPARK MAX + NEO swerve modules, CANcoders, and a Pigeon 2, configured
through YAGSL and YAMS. Autos use PathPlanner. Before changing a file, read it and any
file it calls. Follow the patterns already in the code rather than introducing new ones.

This project is **partway through a port from 2026**, so don't assume everything
works yet. Read the code before relying on it, and tell the student when something
looks unfinished. Old commented-out code shows what was ported, not what runs today.

## How to talk while doing this

Students are learning Java and robotics at the same time. When you change code:
- Say which file you're changing and why, in robot terms ("this sets how fast the
  drive wheels are allowed to speed up").
- After the change, explain what the robot will do differently and how to test
  it safely.
- Keep changes small: one behavior per change, so it's easy to test and to undo.
- Teach the pattern as you go ("Buttons get hooked up in `DriverButtons`, and
  module settings live in the swerve JSON files").

## Where things live

```text
src/main/java/frc/robot/
  Main.java            entry point (only the startRobot call; don't edit)
  Robot.java           extends OpModeRobot; creates each mechanism once (as a public
                       field) and runs the Commands v3 scheduler. No RobotContainer.
  Constants.java       tunable numbers used by the Java code
  mechanisms/          one class per mechanism; owns its motors/hardware
    SwerveMechanism      drivetrain, odometry, PathPlanner setup, driveToPose
  opmodes/
    teleop/
      AngularVelocityTeleop  @Teleop OpMode: default drive command + calls DriverButtons
      DriverButtons          driver controller button bindings
    auto/
      AutoOpMode             @Autonomous OpMode: auto chooser + NamedCommands
src/main/deploy/       files copied to the Systemcore
  swerve/              YAGSL drivetrain configuration
    swervedrive.json     gyro and module list
    modules/             one file per module, plus physical and PID properties
  pathplanner/         autos, paths, navgrid, and robot settings
vendordeps/            vendor library versions (team decision to change)
```

## WPILib 2027 rules

Most online examples are for 2026 or an older alpha. Check an API exists in this
version before using it:

- Imports use `org.wpilib`, not `edu.wpi.first`. Examples:
  `org.wpilib.command3.Command`, `org.wpilib.math.geometry.Pose2d`.
- `robotInit()` is gone. Initialization goes in the `Robot()` constructor or field
  initializers.
- The robot is an `OpModeRobot`. Teleop and auto modes are classes annotated
  `@Teleop(name = ...)` / `@Autonomous(name = ...)` that `implements OpMode` and take
  `Robot` in their constructor. The driver picks the OpMode on the Driver Station. Clean
  up anything an OpMode publishes in its `close()` (as `AutoOpMode` removes its chooser).
- `DriverStation` is split, mainly into `MatchState` (alliance and match data) and
  `RobotState` (enabled, disabled, and so on).
- Test mode is now **Utility** mode (`utilityInit`, `utilityPeriodic`).
- Constants and enum values are ALL_CAPS, like `Alliance.RED`.
- Speeds became velocities, like `ChassisVelocities`.
- `MotorController.set()` became `setThrottle()`.
- The scheduler is Commands v3's `Scheduler.getDefault()`; `Robot.robotPeriodic()`
  calls `scheduler.run()`. Don't add `CommandScheduler` (that's v2).
- `CAN` device classes take a `CANPort` enum instead of an integer.
- `RobotController` time functions now return nanoseconds, not microseconds. This one
  won't cause a compile error, so check the units.
- `SmartDashboard`, `SendableChooser`, and `Sendable` only survive through a temporary
  shim that will be removed before kickoff. New work should prefer the Telemetry and
  Tunables APIs, and `Selectable` replaces `SendableChooser`. Don't convert existing
  code unless that's the task.
- Shuffleboard, SmartDashboard the app, PathWeaver, and RobotBuilder are gone. Use
  Elastic or AdvantageScope for dashboards.
- This project uses **Commands v3** (`org.wpilib.command3`), plus the matching
  `yams.commands3`, `swervelib.commands3`, and `com.pathplanner.lib.command3` packages.
  Never add `command2` / `commands2` imports or vendordeps; most online examples
  (and 2026 code) are v2, so translate them rather than copying.

## Conventions

### Constants
- Java tunables go in `Constants.java`, in the inner class for their area
  (`OperatorConstants` today). Add a new inner class for a new mechanism.
- Use `public static final`. Existing names mix `kDriverControllerPort` and `DEADBAND`,
  so match the nearby code.
- Add a short comment saying what the value does and its units (m/s, volts,
  seconds, amps).

### Swerve configuration
- Motor IDs, encoder offsets, gear ratios, and current limits live in
  `src/main/deploy/swerve/` as JSON, not in `Constants.java`.
- `SwerveMechanism` loads this folder (`swerve`) by path. If the folder moves, change
  the code too, and check they match. A wrong path only fails when the robot starts.
- Simulation uses `modules/pidfproperties_sim.json` for its PID values; real-robot PID
  is `modules/pidfproperties.json`. Tuning one doesn't change the other.
- YAMS wraps the drivetrain with `SwerveDriveConfig` (`yams.commands3`), which also
  holds the translation/rotation PID used by `driveToPose`. YAGSL parses the JSON
  (`swervelib.commands3.SwerveParser`). The APIs are changing, so read how
  `SwerveMechanism` uses them rather than copying 2026 YAGSL examples.
- PathPlanner has its own copy of the robot's measurements in
  `src/main/deploy/pathplanner/settings.json`. When mass, module positions, gearing,
  or current limits change, update both places. Mind the units: the YAGSL files use
  inches for module locations and the PathPlanner file uses meters.

### Mechanisms (v3's name for subsystems)
- `implements Mechanism`, live in `mechanisms/`, create and configure their own
  hardware in the constructor.
- Create each mechanism once, as a public field on `Robot` (like `swerve`).
- A mechanism's `periodic()` is called explicitly from `Robot.robotPeriodic()` (and
  `simulationPeriodic()` from `Robot.simulationPeriodic()`). A new mechanism needs
  those calls added, or its periodic code never runs.
- Expose simple methods or command factories (`zeroGyro()`, `lockPose()`,
  `driveToPose(pose)`), not raw motor objects.

### Commands (v3)
- Commands are built from factories, not subclasses. Patterns already in the code:
  - `mechanism.run(coroutine -> { while (true) { ...; coroutine.yield(); } })` for a
    command that runs until interrupted (the default drive command).
  - `mechanism.runRepeatedly(() -> ...)` for a repeating action (`lockPose`).
  - `Command.requiring(mechanism).executing(coroutine -> ...)` for a one-shot action
    that needs the mechanism (`zeroGyro`).
  - `Command.noRequirements(coroutine -> ...)` for one that touches no mechanism, and
    `coroutine.await(otherCommand)` to run another command and wait for it.
- **Every command gets `.named("...")`.** The name shows up in telemetry and logs.
- A loop inside a command must call `coroutine.yield()` each pass, or it freezes the
  whole robot program.
- Make sure motors stop when the command ends or is interrupted.

### Autos
- Make them in the **PathPlanner app**. They're saved in
  `src/main/deploy/pathplanner/autos` and `paths`. Don't hand-edit those files unless
  you have to, and keep a PathPlanner version compatible with the vendordep.
- `AutoOpMode` builds the chooser with `AutoBuilder.buildAutoChooser("Default Auto")`
  and publishes it with `Tunables.publish("Auto Selector", ...)` (a `Selectable`, not a
  `SendableChooser`). There is no automatic Left→Right mirroring any more; each side
  needs its own auto, or the mirroring has to be added back.
- Named commands (`NamedCommands.registerCommand`) must be registered in `AutoOpMode`
  before the chooser is built. An auto that uses an unregistered name won't run that step.
- `SwerveMechanism.setupPathPlanner()` (called from its constructor) must run before
  the auto chooser is built.
- Only change the default auto if the student asks.

### Button bindings (`opmodes/teleop/DriverButtons.bind`)
- Use `CommandXboxController` triggers: `whileTrue` for hold-to-run, `onTrue`
  for press-once, `toggleOnTrue` for press-on/press-off.
- Put a comment above each binding naming the **actual** button.
- The controller is created in the teleop OpMode (`AngularVelocityTeleop`) and passed
  to `DriverButtons.bind(robot, controller)`. A new teleop OpMode must call it too.
- **Check for button clashes before adding a binding.** Today: Y zeroes the gyro,
  X (hold) locks the wheels, B (hold) drives to the pose (3 m, 3 m, 180°). List every
  existing binding first.
- The default drive command (set in `AngularVelocityTeleop`) uses alliance-relative
  control with a 0.05 deadband written inline, not `Constants.DEADBAND`. Driving feel
  changes need the drivers' input.
- When bindings change, the PR description must list them, since drivers need
  to know.

## Ask a human before changing these

These can break hardware, trip breakers, or make the robot unsafe. Explain the
risk and get a clear yes:

- **CAN IDs and gyro ID**: must match the physical wiring.
- **Absolute encoder offsets** (`absoluteEncoderOffset`): a wrong offset points a
  wheel the wrong way, so the robot can lurch when enabled.
- **Motor, encoder, and gyro inversion** (`inverted`, `absoluteEncoderInverted`,
  `invertedIMU`): a wrong setting can make the drivetrain spin out of control.
- **Current limits** (`currentLimit`, `driveCurrentLimit`): raising them can trip
  breakers or burn motors.
- **Gear ratios and conversion factors**, and **max speed**.
- Field-orientation and alliance-flip logic.
- `vendordeps/*.json`, `build.gradle`, `settings.gradle`,
  `.wpilib/wpilib_preferences.json` (team number).
- Removing a safety timeout or `isFinished` condition in an auto.

After changing inversion or offsets, the first test is with the robot **on blocks**,
wheels off the ground.

## After changing code

1. `bash ./gradlew build` must pass (`build-deploy`).
2. Explain how to test it on the robot safely, or in sim (`bash ./gradlew simulateJava`).
3. Commit with a message saying what changed on the robot (`git-workflow`).
