package iscot.client.net;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.List;
import java.util.function.Consumer;

import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.Event;
import iscot.events.RegistrationEvent;

public class ServerConnection {

	private final Socket socket;
	private final ObjectOutputStream out;
	private final ObjectInputStream in;
	private final int deviceId;

	public ServerConnection(String ip, int porto, Type tipo, Areas area, List<Class<? extends Event>> interesses)
			throws IOException {
		socket = new Socket(ip, porto);
		try {
			in = new ObjectInputStream(socket.getInputStream());
			out = new ObjectOutputStream(socket.getOutputStream());
			out.flush();

			enviar(new RegistrationEvent(tipo, area, interesses));
			Object resposta = in.readObject();
			if (!(resposta instanceof RegistrationEvent) || ((RegistrationEvent) resposta).getDeviceId() < 0) {
				throw new IOException("O servidor recusou o registo (" + tipo + ", " + area + ").");
			}
			deviceId = ((RegistrationEvent) resposta).getDeviceId();
		} catch (IOException | ClassNotFoundException e) {
			socket.close();
			throw (e instanceof IOException) ? (IOException) e : new IOException(e);
		}
	}

	public int getDeviceId() {
		return deviceId;
	}

	public void enviar(Event evento) throws IOException {
		synchronized (out) {
			out.writeObject(evento);
			out.reset();
			out.flush();
		}
	}

	public void iniciarRececao(Consumer<Event> aoReceber, Runnable aoDesligar) {
		Thread rececao = new Thread(() -> {
			try {
				while (true) {
					Object o = in.readObject();
					if (o instanceof Event) {
						aoReceber.accept((Event) o);
					}
				}
			} catch (IOException | ClassNotFoundException e) {
			} finally {
				aoDesligar.run();
			}
		}, "Rececao-#" + deviceId);
		rececao.setDaemon(true);
		rececao.start();
	}

	public void fechar() {
		try {
			socket.close();
		} catch (IOException e) {

		}
	}
}
