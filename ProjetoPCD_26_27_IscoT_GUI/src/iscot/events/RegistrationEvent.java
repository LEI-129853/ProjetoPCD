package iscot.events;

import java.util.ArrayList;
import java.util.List;

import iscot.enums.Areas;
import iscot.enums.Type;

public class RegistrationEvent extends Event {
	private static final long serialVersionUID = 1L;

	private final Type type;
	private final ArrayList<Class<? extends Event>> interesses = new ArrayList<>();
	private int deviceId = -1;

	public RegistrationEvent(Type type, Areas area) {
		super(area);
		this.type = type;
	}

	public RegistrationEvent(Type type, Areas area, List<Class<? extends Event>> interesses) {
		this(type, area);
		if (interesses != null) {
			this.interesses.addAll(interesses);
		}
	}

	public Type getType() {
		return type;
	}

	public List<Class<? extends Event>> getInteresses() {
		return new ArrayList<>(interesses);
	}

	public int getDeviceId() {
		return deviceId;
	}

	public void setDeviceId(int deviceId) {
		this.deviceId = deviceId;
	}

	@Override
	public String toString() {
		return "RegistrationEvent[" + type + ", " + getArea() + ", id=" + deviceId + "]";
	}
}
