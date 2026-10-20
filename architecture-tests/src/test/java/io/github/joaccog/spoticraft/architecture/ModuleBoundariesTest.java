package io.github.joaccog.spoticraft.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "io.github.joaccog.spoticraft", importOptions = ImportOption.DoNotIncludeTests.class)
class ModuleBoundariesTest {
    private static final String API = "io.github.joaccog.spoticraft.api..";
    private static final String CORE = "io.github.joaccog.spoticraft.core..";
    private static final String INFRA = "io.github.joaccog.spoticraft.infra..";
    private static final String COMMON = "io.github.joaccog.spoticraft.common..";
    private static final String FABRIC = "io.github.joaccog.spoticraft.fabric..";
    private static final String NEOFORGE = "io.github.joaccog.spoticraft.neoforge..";

    private static final String[] MINECRAFT_AND_LOADERS = {
        "net.minecraft..", "com.mojang..", "net.fabricmc..", "net.neoforged.."
    };

    @ArchTest
    static final ArchRule apiDependsOnNoOtherModule = noClasses()
            .that()
            .resideInAPackage(API)
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(CORE, INFRA, COMMON, FABRIC, NEOFORGE);

    @ArchTest
    static final ArchRule coreDependsOnlyOnApi = noClasses()
            .that()
            .resideInAPackage(CORE)
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(INFRA, COMMON, FABRIC, NEOFORGE);

    @ArchTest
    static final ArchRule infraDoesNotReachMinecraftModules = noClasses()
            .that()
            .resideInAPackage(INFRA)
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(COMMON, FABRIC, NEOFORGE);

    @ArchTest
    static final ArchRule apiCoreAndInfraAreMinecraftFree = noClasses()
            .that()
            .resideInAnyPackage(API, CORE, INFRA)
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(MINECRAFT_AND_LOADERS);

    @ArchTest
    static final ArchRule coreUsesOnlyStandardInjectionAnnotations = noClasses()
            .that()
            .resideInAPackage(CORE)
            .should()
            .dependOnClassesThat()
            .resideInAPackage("dagger..");

    @ArchTest
    static final ArchRule commonIsLoaderIndependent = noClasses()
            .that()
            .resideInAPackage(COMMON)
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("net.fabricmc..", "net.neoforged..", FABRIC, NEOFORGE);
}
