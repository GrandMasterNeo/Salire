package org.piepmeyer.gauguin.creation.cage

/** Expanded geometry is selectable by controlled JVM probes while its workload is reviewed. */
enum class CageRepertoire {
    Existing, Expanded;

    val classic: List<GridCageType>
        get() = if (this == Existing) GridCageType.classicCageTypes() else GridCageType.entries

    val merge: List<GridCageType>
        get() = if (this == Existing) existingMerge else GridCageType.entries

    companion object {
        private val existingMerge = GridCageType.entries.filter { it.coordinates.size <= 4 }
    }
}
