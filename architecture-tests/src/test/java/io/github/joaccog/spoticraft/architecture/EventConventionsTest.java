package io.github.joaccog.spoticraft.architecture;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.lang.conditions.ArchConditions.be;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import io.github.joaccog.spoticraft.api.event.Event;

/** Events are immutable records in sealed hierarchies (ADR-0004). */
@AnalyzeClasses(packages = "io.github.joaccog.spoticraft", importOptions = ImportOption.DoNotIncludeTests.class)
class EventConventionsTest {
    @ArchTest
    static final ArchRule eventsAreRecords = classes()
            .that()
            .areAssignableTo(Event.class)
            .and()
            .areNotInterfaces()
            .should()
            .beRecords()
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule eventHierarchiesAreSealed = classes()
            .that()
            .areInterfaces()
            .and()
            .areAssignableTo(Event.class)
            .and()
            .doNotHaveFullyQualifiedName(Event.class.getName())
            .should(be(describe("sealed", JavaClass::isSealed)))
            .allowEmptyShould(true);
}
