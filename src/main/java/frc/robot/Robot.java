package frc.robot;

import org.wpilib.framework.OpModeRobot;
import org.wpilib.networktables.NetworkTableInstance;

import frc.robot.mechanisms.SwerveMechanism;
import frc.robot.mechanisms.TestShooter;

import org.wpilib.command3.*;

public class Robot extends OpModeRobot {

  public final SwerveMechanism swerve = new SwerveMechanism();
  public final TestShooter shooter = new TestShooter();

  private final Scheduler scheduler = Scheduler.getDefault();

  

  @Override
  public void robotPeriodic()
  {
    swerve.periodic();
    scheduler.run();
  }

  @Override
  public void simulationPeriodic()
  {
    swerve.simulationPeriodic();
    shooter.simulationPeriodic();
  }
}
