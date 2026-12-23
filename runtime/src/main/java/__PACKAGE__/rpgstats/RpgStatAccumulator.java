package __PACKAGE__.rpgstats;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Accumulates base values and modifiers of statistics without changing any base value.
 * <p>
 * Final value formula: {@code final = (base + sum(additive)) * product(1 + multiplicative)}. Multiplicative values
 * are fractions ({@code 0.10} is +10%). The class is pure Java and has no Minecraft dependencies.
 */
public final class RpgStatAccumulator {

	/** stat id -> [0] base sum, [1] additive sum, [2] multiplicative product factor */
	private final Map<String, double[]> values = new LinkedHashMap<>();

	private double[] entry(String statId) {
		return values.computeIfAbsent(statId, key -> new double[] { 0.0, 0.0, 1.0 });
	}

	public void addBase(String statId, double value) {
		if (statId != null && Double.isFinite(value))
			entry(statId)[0] += value;
	}

	public void addAdditive(String statId, double value) {
		if (statId != null && Double.isFinite(value))
			entry(statId)[1] += value;
	}

	/**
	 * Adds a multiplicative modifier as a fraction. A fraction of {@code 0.10} increases the total by 10%. Factors
	 * are clamped so that a single modifier can never turn a value negative.
	 */
	public void addMultiplicative(String statId, double fraction) {
		if (statId != null && Double.isFinite(fraction))
			entry(statId)[2] *= Math.max(0.0, 1.0 + fraction);
	}

	public double getBase(String statId) {
		double[] value = statId == null ? null : values.get(statId);
		return value == null ? 0.0 : value[0];
	}

	public double getAdditiveTotal(String statId) {
		double[] value = statId == null ? null : values.get(statId);
		return value == null ? 0.0 : value[1];
	}

	public double getMultiplier(String statId) {
		double[] value = statId == null ? null : values.get(statId);
		return value == null ? 1.0 : value[2];
	}

	/** Returns the final computed value: {@code (base + additive) * multiplier}. */
	public double getFinal(String statId) {
		double[] value = statId == null ? null : values.get(statId);
		if (value == null)
			return 0.0;
		return (value[0] + value[1]) * value[2];
	}

	public boolean hasStat(String statId) {
		return statId != null && values.containsKey(statId);
	}

	/** Returns an unmodifiable snapshot of all final values. */
	public Map<String, Double> snapshotFinal() {
		Map<String, Double> result = new LinkedHashMap<>();
		for (Map.Entry<String, double[]> entry : values.entrySet())
			result.put(entry.getKey(), (entry.getValue()[0] + entry.getValue()[1]) * entry.getValue()[2]);
		return Collections.unmodifiableMap(result);
	}

	/** Merges another accumulator into this one. */
	public void merge(RpgStatAccumulator other) {
		if (other == null)
			return;
		for (Map.Entry<String, double[]> entry : other.values.entrySet()) {
			double[] target = entry(entry.getKey());
			double[] source = entry.getValue();
			target[0] += source[0];
			target[1] += source[1];
			target[2] *= source[2];
		}
	}
}
