package com.adp.bizora.products.domain;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/** A unit catalog aggregate owning direct conversion factors to other units of the same dimension. */
public final class UnitOfMeasure {
    private final UnitOfMeasureId unitId;
    private final String name;
    private final String note;
    private final UOMType type;
    private final Set<UOMFactor> factors = new HashSet<>();

    private UnitOfMeasure(UnitOfMeasureId unitId, String name, String note, UOMType type) {
        this.unitId = Objects.requireNonNull(unitId, "Unit of measure id is required");
        this.name = DomainValues.requiredText(name, "Unit of measure name", 120);
        this.note = DomainValues.optionalText(note, "Unit of measure note", 500);
        this.type = Objects.requireNonNull(type, "Unit of measure type is required");
    }

    public static UnitOfMeasure create(UnitOfMeasureId unitId, String name, String note, UOMType type) {
        return new UnitOfMeasure(unitId, name, note, type);
    }

    public UnitOfMeasureId unitId() {
        return unitId;
    }

    public String name() {
        return name;
    }

    public String note() {
        return note;
    }

    public UOMType type() {
        return type;
    }

    public Set<UOMFactor> factors() {
        return Set.copyOf(factors);
    }

    public void addFactor(UnitOfMeasure target, BigDecimal factor) {
        UOMFactor conversion = conversion(target, factor);
        if (factors.stream().anyMatch(existing -> existing.targetId().equals(target.unitId()))) {
            throw new IllegalStateException("A conversion for this unit already exists");
        }
        factors.add(conversion);
    }

    public void updateFactor(UnitOfMeasure target, BigDecimal factor) {
        UOMFactor replacement = conversion(target, factor);
        factors.remove(requireFactor(target.unitId()));
        factors.add(replacement);
    }

    public void removeFactor(UnitOfMeasureId targetId) {
        factors.remove(requireFactor(targetId));
    }

    public BigDecimal convert(BigDecimal quantity, UnitOfMeasureId targetId) {
        BigDecimal value = DomainValues.nonNegative(quantity, "Conversion quantity");
        Objects.requireNonNull(targetId, "Target unit id is required");
        return targetId.equals(unitId) ? value : value.multiply(requireFactor(targetId).factor()).stripTrailingZeros();
    }

    private UOMFactor conversion(UnitOfMeasure target, BigDecimal factor) {
        Objects.requireNonNull(target, "Target unit is required");
        if (unitId.equals(target.unitId())) {
            throw new IllegalArgumentException("A unit cannot have a conversion to itself");
        }
        if (type != target.type()) {
            throw new IllegalArgumentException("Conversion units must have the same dimension");
        }
        return new UOMFactor(target.unitId(), factor);
    }

    private UOMFactor requireFactor(UnitOfMeasureId targetId) {
        Objects.requireNonNull(targetId, "Target unit id is required");
        return factors.stream().filter(factor -> factor.targetId().equals(targetId)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unit conversion not found"));
    }
}
