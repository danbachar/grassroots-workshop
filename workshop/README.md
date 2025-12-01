**Purpose**

This README focuses on reproducing the empirical BLE testbed measurements and the simulation experiments used in this project. It gives step-by-step setup and run instructions, expected outputs and how to customize key parameters (communication range, advertisement interval, maximum peer degree). The instructions assume macOS for development and Raspberry Pi devices for the BLE testbed.

**Repository layout (relevant)**
- `main.tex` — paper source describing the experiments and results.
- `figures/` — plots used in the paper (expected outputs from testbed and simulations).
- `build/` — LaTeX build artifacts (created by `make`).

If you want to add scripts or simulation configs, create the following directories:
- `testbed/` — host scripts for BLE advertising and scanning (e.g. `advertise.py`, `scan_collect.py`).
- `sim/one/` — The ONE simulator scenarios and config files.

**Prerequisites**
- On macOS (development):
	- `pdflatex`, `bibtex` (for building the paper) — install MacTeX or TeX Live.
	- `python3` (3.8+) and `pip` for data processing.
	- Java 8+ to run The ONE simulator (if using the same simulator described in the paper).
- On Raspberry Pi (testbed nodes):
	- Raspberry Pi OS (64-bit recommended for Pi 3B+ and later).
	- BlueZ (System Bluetooth stack) and Python BLE packages (e.g., `bluepy`, `bleak`, or `pybluez`) depending on your implementation.

Hardware used in the experiments (same as described in `main.tex`): Raspberry Pi 3B+ (Cypress CYW43455 wireless chip) with stable power supplies and optionally external antennas for consistent results.

BLE testbed — overview
- Goal: Collect RSSI and advertisement-reception statistics across multiple distances and tx power settings.
- Typical roles:
	- Advertiser (transmitter): sends periodic BLE advertisements at configured interval and TX power.
	- Scanner (receiver): continuously scans for advertisements and logs timestamp, RSSI, tx-power (if available), and advertiser identifier.

Minimal example workflows (testbed)

1) Prepare the advertiser node (Raspberry Pi):

```bash
# install system dependencies
sudo apt update && sudo apt install -y bluez python3 python3-pip
# on some OS images you may need to enable bluetoothctl

# Example advertiser using `hcitool`/`bluetoothctl` or a Python script:
# (Replace with your advertise script or tool of choice)
sudo hciconfig hci0 up
# start advertising (example uses external script `testbed/advertise.py`)
python3 testbed/advertise.py --interval 20ms --tx-power 0 --adv-name TXNODE
```

2) Prepare the scanner node (Raspberry Pi):

```bash
sudo apt update && sudo apt install -y bluez python3 python3-pip
pip3 install bluepy pandas
# Example scanning command (replace with your script)
python3 testbed/scan_collect.py --scan-window 60s --out data/run1_rssi.csv
```

3) Data format (recommended CSV columns)
- `timestamp` — Unix epoch in seconds or ISO8601
- `adv_id` — advertiser identifier (MAC or unique ID)
- `rssi` — received signal strength (dBm)
- `tx_power` — transmitter power (dBm) if available
- `distance_m` — experimental distance step (meters)

4) Measurement procedure (matching the paper)
- Place advertiser at a fixed location.
- Move the scanner to a sequence of distances (e.g., 0m, 5m, 10m, 20m, 30m, 40m, ...). At each distance:
	- Run the scanner script for a fixed window (paper used 1 minute windows per distance).
	- Repeat each distance step multiple times (paper used 20 repeats) and store each run in separate CSV files.

Processing the testbed outputs
- Use Python scripts (pandas, numpy, matplotlib) to aggregate runs, compute RSSI CDFs, means, and derive path-loss fits. Example (simplified):

```bash
pip3 install pandas numpy matplotlib scipy
python3 tools/aggregate_rssi.py --input data/ --out figures/rssi_cdf.png
```

Simulation (The ONE) — overview
- The paper uses The ONE simulator to evaluate message delivery under different communication radii and constrained peer degree settings. The simulator scenarios should model node placement (clustered layout), message generation and an epidemic routing module.

Prerequisites for The ONE
- Java 8+ installed (macOS or Linux). Download The ONE from its website or use the jar.

Typical workflow (simulation)

1) Prepare a scenario file in `sim/one/` describing:
	 - Map or movement model (static positions for the experiments in the paper).
	 - Node groups (clusters), node counts and coordinates.
	 - Communication range and maximum peer degree (these are parameters to sweep).
	 - Epidemic router settings and message sizes (paper used 247 bytes BLE MTU).

2) Run a scenario from the command line (example):

```bash
# run The ONE simulator (example jar name `TheOne.jar`)
java -jar TheOne.jar -scenario sim/one/clustered.scen
```

3) Automate parameter sweeps (ranges and max degrees)
- Use a small script to iterate over radii and max-degree values, run the simulator, and collect outputs (delivery ratio, latency, degree distribution). Example pseudo-command:

```bash
for R in 10 20 40 60 80 90; do
	for DEG in 1 2 5 10 20; do
		java -jar TheOne.jar -scenario sim/one/clustered.scen -Dcom.range=$R -Dcom.maxdeg=$DEG -o sim_out/r_${R}_d_${DEG}
	done
done
```

Expected simulation outputs
- The ONE typically writes per-message logs and summary statistics. Extract degree distributions, delivery ratio and latency per run and compute the resilience metrics (L0, Gini, S-Score) in a post-processing script.

Post-processing and plotting
- Provide scripts in `tools/` (recommended) to compute metrics from both testbed CSVs and simulator output. Key outputs for the paper's figures:
	- `rssi_cdf.png` — testbed RSSI distributions
	- `degree_vs_centralization_inter_cluster.png` — Gini/CS vs. max degree
	- `latency_vs_centralization.png` — latency vs. centralization

Customization and tips
- Use `Makefile.conf.mk` to lock in local LaTeX build variables if you also want to rebuild the paper (`Makefile` is in repo root).
- When running testbed experiments, log environmental data (weather, obstacles) and use stable power for Raspberry Pis to avoid variable TX behavior.
- When using The ONE, set a fixed random seed for reproducibility and run multiple seeds for statistical significance (paper used 25 runs per config).

Troubleshooting
- No ads received at longer distances: check TX power and antenna orientation; increase scan window and verify `hci0` is up.
- The ONE fails to run: verify Java version and that the `TheOne.jar` file is present and executable with `java -jar TheOne.jar`.

Appendix: example scripts (placeholders)
- `testbed/advertise.py` — configures the local adapter and sends periodic advertisements. Arguments: `--interval`, `--tx-power`, `--adv-name`.
- `testbed/scan_collect.py` — performs scans, filters by advertiser name/MAC and writes CSV to `data/`.
- `sim/run_sweep.sh` — runs The ONE parameter sweep and stores raw outputs into `sim_out/`.
- `tools/aggregate_rssi.py` and `tools/postprocess_sim.py` — aggregate CSVs / simulator logs and compute metrics.

If you want, I can:
- add minimal example `scan_collect.py` and `advertise.py` placeholder scripts (Python) in `testbed/` to get you started; or
- scaffold a `sim/one/clustered.scen` template and a `sim/run_sweep.sh` wrapper to automate runs.

