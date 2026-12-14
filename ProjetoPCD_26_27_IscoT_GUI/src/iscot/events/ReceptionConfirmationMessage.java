package iscot.events;

import iscot.enums.Areas;
import iscot.enums.ConfirmationStatus;

public class ReceptionConfirmationMessage extends Event {
	private static final long serialVersionUID = 1L;

	private final Event event;
	private final int deviceId;
	private final ConfirmationStatus status;
	private final String detalhe;

	public ReceptionConfirmationMessage(Event event, int deviceId, Areas area, ConfirmationStatus status,
			String detalhe) {
		super(area);
		this.event = event;
		this.deviceId = deviceId;
		this.status = status;
		this.detalhe = detalhe;
	}

	public Event getEvent() {
		return event;
	}

	public int getDeviceId() {
		return deviceId;
	}

	public ConfirmationStatus getStatus() {
		return status;
	}

	public String getDetalhe() {
		return detalhe;
	}

	@Override
	public String toString() {
		return "ReceptionConfirmationMessage[event=" + event + " #" + event.getId() + ", deviceId=" + deviceId
				+ ", status=" + status + (detalhe != null ? ", " + detalhe : "") + "]";
	}
}
