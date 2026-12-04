package frc.robot.mechanisms;

import com.revrobotics.spark.SparkLowLevel.MotorType;
import com.revrobotics.spark.SparkMax;
import com.revrobotics.spark.config.SparkMaxConfig;

import frc.robot.Constants;

import org.wpilib.command3.Command;
import org.wpilib.command3.Mechanism;
import org.wpilib.hardware.bus.CANPort;
import org.wpilib.math.system.DCMotor;
import org.wpilib.math.system.Models;
import org.wpilib.networktables.DoublePublisher;
import org.wpilib.networktables.NetworkTable;
import org.wpilib.networktables.NetworkTableInstance;
import org.wpilib.simulation.FlywheelSim;

import com.revrobotics.ResetMode;
import com.revrobotics.sim.SparkMaxSim;
import com.revrobotics.PersistMode;
import com.revrobotics.spark.SparkClosedLoopController;
import com.revrobotics.spark.SparkLowLevel.ControlType;
import org.wpilib.units.Units;



public class TestShooter implements Mechanism {

    private SparkMax shooterMotor;
    private SparkClosedLoopController shooterController;
    private final SparkMaxSim motorSim;
    private final FlywheelSim physicsSim;
    private final NetworkTable shooterTable = NetworkTableInstance.getDefault().getTable("Shooter");
    private final DoublePublisher simVelocityPub = shooterTable.getDoubleTopic("SimVelocityRPM").publish();
    private final DoublePublisher targetVelocityPub = shooterTable.getDoubleTopic("TargetVelocityRPM").publish();

    public TestShooter() {
        // TODO Auto-generated constructor stub
        SparkMaxConfig config = new SparkMaxConfig();
        config.smartCurrentLimit(40).closedLoop.p(0.00222 * (Constants.IS_SIMULATION ? Constants.SIM_PID_MULTIPLIER : 1)).i(0).d(0.000015).feedForward.kS(1.5);
        shooterMotor = new SparkMax(CANPort.CAN_S0, 1, MotorType.kBrushless);
        shooterMotor.configure(config, ResetMode.kResetSafeParameters, PersistMode.kPersistParameters);
        shooterController = shooterMotor.getClosedLoopController();
        DCMotor gearbox = DCMotor.getNEO(1);
        motorSim = new SparkMaxSim(shooterMotor, gearbox);

        physicsSim = new FlywheelSim(
        Models.flywheelFromPhysicalConstants(gearbox, 0.005, 1.0),
        gearbox);

        
    }

    public void setShooterSpeed(double speed) {
        shooterMotor.setThrottle(speed);
    }
    
    public void periodic() {
        // TODO Auto-generated method stub

    }

    

    public Command Stop(){
        return Command.requiring(this).executing( coroutine -> {
            shooterMotor.stopMotor();
        }).named("Stop Shooter");
    }

    public Command Shoot(){
        return run( coroutine -> {
            while(true){
            shooterController.setSetpoint(4000, ControlType.kVelocity);
            targetVelocityPub.set(4000);
            coroutine.yield();
            
    }}).named("Shoot");
    }

    public void simulationPeriodic() {
    double busVoltage = 12.0;

        physicsSim.setInput(motorSim.getAppliedOutput() * busVoltage);
        physicsSim.update(0.02);

        double rpm = physicsSim.getAngularVelocity()*180/Math.PI;
        motorSim.iterate(rpm, busVoltage, 0.02);

        // Publish the updated velocity to NetworkTables
        simVelocityPub.set(rpm);
}

}
