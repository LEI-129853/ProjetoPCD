package iscot.events;

import java.io.Serializable;
import iscot.enums.Areas;

public abstract class Event implements Serializable {
	private static final long serialVersionUID = 1L;

	private final Areas area;
	private final long timestamp;

	private long id = -1;
	private int origem = -1;

	public Event(Areas area) {
		this.area = area;
		this.timestamp = System.currentTimeMillis();
	}

	public Areas getArea() {
		return area;
	}

	public long getTimestamp() {
		return timestamp;
	}

	public long getId() {
		return id;
	}

	public void setId(long id) {
		this.id = id;
	}

	public int getOrigem() {
		return origem;
	}

	public void setOrigem(int origem) {
		this.origem = origem;
	}

	@Override
	public String toString() {
		return getClass().getSimpleName() + "[" + area + "]";
	}
}
