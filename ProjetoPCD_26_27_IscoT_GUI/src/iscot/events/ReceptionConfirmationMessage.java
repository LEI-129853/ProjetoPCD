package iscot.events;

import iscot.enums.Areas;
import iscot.enums.ConfirmationStatus;

/**
 * Confirmação enviada ao servidor por um cliente depois de consumir um evento:
 * { event, deviceId, status: OK/NOK } (secção 2.3 do enunciado).
 *
 * É com estas confirmações que o servidor faz countdown() no latch do evento.
 * As confirmações dos atuadores são ainda reencaminhadas ao decisor que deu
 * a ordem, para ele saber se todos os atuadores a cumpriram.
 */
public class ReceptionConfirmationMessage extends Event {
	private static final long serialVersionUID = 1L;

	private final Event event;
	private final int deviceId;
	private final ConfirmationStatus status;
	private final String detalhe;

	public ReceptionConfirmationMessage(Event event, int deviceId, Areas area,
			ConfirmationStatus status, String detalhe) {
		super(area);
		this.event = event;
		this.deviceId = deviceId;
		this.status = status;
		this.detalhe = detalhe;
	}

	public Event getEvent() { return event; }
	public int getDeviceId() { return deviceId; }
	public ConfirmationStatus getStatus() { return status; }
	public String getDetalhe() { return detalhe; }

	@Override
	public String toString() {
		return "ReceptionConfirmationMessage[event=" + event + " #" + event.getId()
				+ ", deviceId=" + deviceId + ", status=" + status
				+ (detalhe != null ? ", " + detalhe : "") + "]";
	}
}
