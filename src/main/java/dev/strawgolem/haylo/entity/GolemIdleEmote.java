package dev.strawgolem.haylo.entity;

public enum GolemIdleEmote {
	NONE(0),
	NAP_BY_LIGHT(1),
	PIROUETTE(2),
	ADMIRE_PLANT(3),
	WAVE(4);

	private final int id;

	GolemIdleEmote(int id) {
		this.id = id;
	}

	public int id() {
		return id;
	}

	public static GolemIdleEmote byId(int id) {
		for (GolemIdleEmote emote : values()) {
			if (emote.id == id) {
				return emote;
			}
		}
		return NONE;
	}
}
