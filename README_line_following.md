# Lego FLL Line Following Code

PID-based line following for First Lego League (FLL) robots.

## Files

| File | Platform | Library |
|------|----------|---------|
| `line_following_spike_prime.py` | SPIKE Prime | Pybricks |
| `line_following_ev3.py` | EV3 | ev3dev2 |

## How It Works

The robot reads **reflected light** from a color sensor pointing at the floor
and follows the **right edge** of a black line. A PID controller computes a
steering correction every 10 ms.

```
error      = target_reflection - current_reflection
correction = Kp*error + Ki*integral + Kd*derivative

left_motor  = base_speed + correction
right_motor = base_speed - correction
```

## Hardware Setup

**SPIKE Prime**
- Left drive motor → Port A
- Right drive motor → Port B
- Color sensor (facing down) → Port C

**EV3**
- Left drive motor → Port B
- Right drive motor → Port C
- Color sensor (facing down) → Port S1

## Tuning the PID Constants

Start with only the P term and add D, then I if needed:

1. Set `Kp=1.0, Ki=0, Kd=0` — robot follows line but oscillates
2. **Reduce Kp** until oscillation is mild
3. **Increase Kd** (try 5–8× Kp) to dampen oscillations
4. **Add small Ki** (0.005–0.05) only if the robot consistently drifts

| Speed (BASE_SPEED) | Suggested Kp | Suggested Kd |
|--------------------|-------------|-------------|
| Slow (200 deg/s)   | 0.8 – 1.2   | 5 – 8       |
| Medium (300 deg/s) | 1.0 – 1.5   | 6 – 10      |
| Fast (400+ deg/s)  | 1.5 – 2.5   | 10 – 15     |

## Calibration

Use the `calibrate()` function in each file to auto-detect the black/white
reflection values for your specific floor and lighting, or hard-code `TARGET`
as the midpoint between black and white (typically 40–60).

## Key Functions

### `follow_line(duration, target)`
Follow the line for a set time. Safe for timed FLL runs.

### `follow_line_to_intersection(target, timeout)`
Follow until the sensor detects a full black area (intersection / T-junction),
then stop. Useful for navigating to mission areas on the FLL table.
