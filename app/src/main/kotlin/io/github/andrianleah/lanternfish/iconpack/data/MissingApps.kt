package io.github.andrianleah.lanternfish.iconpack.data

import java.text.Collator
import java.util.Locale

/**
 * The apps still to draw: of the [installed] ones, those the pack has no icon for. It leaves out the system apps that
 * were never updated, as Lanternfish does, the pack itself ([ownPackage]) and the [covered] packages, and sorts the
 * rest by label.
 */
fun missingApps(installed: List<LaunchableApp>, covered: Set<String>, ownPackage: String): List<LaunchableApp> =
    installed
        .filter { !(it.isSystem && !it.isUpdatedSystem) }
        .filter { it.packageName != ownPackage && it.packageName !in covered }
        .sortedWith(compareBy(nameOrder()) { it.label })

/** Lanternfish's order for names: Italian, with case and accents left out. */
internal fun nameOrder(): Collator = Collator.getInstance(Locale.ITALIAN).apply { strength = Collator.PRIMARY }
