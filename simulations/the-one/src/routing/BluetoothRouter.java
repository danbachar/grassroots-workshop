/*
 * Copyright 2010 Aalto University, ComNet
 * Released under GPLv3. See LICENSE.txt for details.
 */
package routing;

import core.Settings;

/**
 * Bluetooth flood message router with drop-oldest buffer and only single transferring
 * connections at a time.
 */
public class BluetoothRouter extends ActiveRouter {

	/** Setting name for maximum parallel transfers */
    public static final String MAX_PARALLEL_TRANSFERS_S = "maxParallelTransfers";

    /** Maximum number of parallel transfers allowed */
    private int maxParallelTransfers = 8;

	/**
	 * Constructor. Creates a new message router based on the settings in
	 * the given Settings object.
	 * @param s The settings object
	 */
	public BluetoothRouter(Settings s) {
		super(s);
		
        if (s.contains(MAX_PARALLEL_TRANSFERS_S)) {
            this.maxParallelTransfers = s.getInt(MAX_PARALLEL_TRANSFERS_S);
        }
	}

	/**
	 * Copy constructor.
	 * @param r The router prototype where setting values are copied from
	 */
	protected BluetoothRouter(BluetoothRouter r) {
		super(r);
		this.maxParallelTransfers = r.maxParallelTransfers;
	}

	@Override
	public void update() {
        // TODO: ActiveRouter supports only 1 message at a time. if I want to include a router that supports >1 simultaneous message, maybe ActiveRouter is not the right one
        // because ActiveRouter has a lot of functions that terminate upon finding one compatible message
        
		super.update();
		if (!canStartTransfer()) {
			return; // transferring, don't try other connections yet
		}

		// Try first the messages that can be delivered to final recipient
		if (exchangeDeliverableMessages() != null) {
			return; // started a transfer, don't try others (yet)
		}

		// then try any/all message to any/all connection
		this.tryAllMessagesToAllConnections();
	}


	@Override
	public BluetoothRouter replicate() {
		return new BluetoothRouter(this);
	}
}
