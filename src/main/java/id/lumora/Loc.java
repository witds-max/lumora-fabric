package id.lumora;

/** Satu titik di dunia (dimensi + posisi + arah pandang). */
public final class Loc {
	public String dim = "minecraft:overworld";
	public double x;
	public double y;
	public double z;
	public float yaw;
	public float pitch;

	public Loc() {
	}

	public Loc(String dim, double x, double y, double z, float yaw, float pitch) {
		this.dim = dim;
		this.x = x;
		this.y = y;
		this.z = z;
		this.yaw = yaw;
		this.pitch = pitch;
	}
}
