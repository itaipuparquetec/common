package br.org.itaipuparquetec.common.infrastructure.events.hubti;

import br.org.itaipuparquetec.common.infrastructure.trail.event.UuidV7Generator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HubtiEventCatalogTest {

    private static final Instant AT = Instant.parse("2026-12-22T10:00:00Z");
    private static final String ACCOUNT_ID = "account-1";
    private static final String ACCOUNT_NAME = "Ana Exemplo";
    private static final String SPACE_ID = "space-1";
    private static final String SPACE_NAME = "Oeste do Paraná";

    private final HubtiEventCatalog hubtiEventCatalog = new HubtiEventCatalog(new UuidV7Generator(Clock.fixed(AT, ZoneOffset.UTC), new Random(7)),
            "hubti-spaces-api", "hubti");

    @ParameterizedTest(name = "{1}")
    @MethodSource("eventsOfTheSpaces")
    void mustBuildEachEventOfTheSpacesWithItsTypeBadgeColorAndPhrase(final Function<HubtiEventCatalog, HubtiEvent> event,
                                                                     final String type,
                                                                     final String badge,
                                                                     final String color,
                                                                     final String phrase) {
        final var messages = event.apply(hubtiEventCatalog).messages().toList();

        assertThat(messages.getFirst())
                .extracting(EventRecordedMessage::type, EventRecordedMessage::badge, EventRecordedMessage::color,
                        EventRecordedMessage::authorId, EventRecordedMessage::source, EventRecordedMessage::occurredAt)
                .containsExactly(type, badge, color, ACCOUNT_ID, "hubti-spaces-api", AT);
        assertThat(phraseOf(messages)).isEqualTo(phrase);
        assertThat(messages.get(messages.size() - 2))
                .extracting(EventRecordedMessage::order, EventRecordedMessage::type, EventRecordedMessage::id, EventRecordedMessage::labelToView)
                .containsExactly(null, AttributeType.SPACE, SPACE_ID, SPACE_NAME);
    }

    @Test
    void mustBuildTheLikeWithTheTypeOfTheItemAndTheContext() {
        final var messages = hubtiEventCatalog.newLiked().by(ACCOUNT_ID, "Luiza Exemplo")
                .item("spaces", "task", "task-1")
                .shownAs("a tarefa", "Coletas de água", "/spaces/#/tasks/task-1")
                .in(AttributeType.SPACE, SPACE_ID, SPACE_NAME)
                .at(AT).build().messages().toList();

        assertThat(messages.getFirst()).extracting(EventRecordedMessage::type, EventRecordedMessage::badge, EventRecordedMessage::color)
                .containsExactly("spaces.task.reacted", "reactions", "#E4151E");
        assertThat(phraseOf(messages)).isEqualTo("Luiza Exemplo curtiu a tarefa Coletas de água");
        assertThat(messages.get(4)).extracting(EventRecordedMessage::type, EventRecordedMessage::id, EventRecordedMessage::url)
                .containsExactly("task", "task-1", "/spaces/#/tasks/task-1");
        assertThat(messages.get(5)).extracting(EventRecordedMessage::order, EventRecordedMessage::id).containsExactly(null, SPACE_ID);
    }

    @Test
    void mustBuildTheLikeWithoutContext() {
        final var hubtiEvent = hubtiEventCatalog.newLiked().by(ACCOUNT_ID, ACCOUNT_NAME)
                .item("spaces", "space", SPACE_ID)
                .shownAs("o espaço", SPACE_NAME, null)
                .at(AT).build();

        assertThat(hubtiEvent.messages().toList().getLast().attributeCount()).isEqualTo(4);
    }

    @Test
    void mustTakeTheMemberAsAuthorWhenNobodyElseDidTheAction() {
        final var hubtiEvent = hubtiEventCatalog.newMemberLinked().member("account-2", "Bruno Exemplo").in(SPACE_ID, SPACE_NAME).at(AT).build();

        final var messages = hubtiEvent.messages().toList();
        assertThat(messages.getFirst().authorId()).isEqualTo("account-2");
        assertThat(messages.get(1)).extracting(EventRecordedMessage::type, EventRecordedMessage::id).containsExactly(AttributeType.ACCOUNT, "account-2");
        assertThat(phraseOf(messages)).isEqualTo("Bruno Exemplo chegou ao espaço 👋");
    }

    @Test
    void mustShowTheMemberFirstAndKeepWhoUnlinkedItAsAuthor() {
        final var hubtiEvent = hubtiEventCatalog.newMemberUnlinked().member("account-2", "Bruno Exemplo").by(ACCOUNT_ID, ACCOUNT_NAME)
                .in(SPACE_ID, SPACE_NAME).at(AT).build();

        final var messages = hubtiEvent.messages().toList();
        assertThat(messages.getFirst().authorId()).isEqualTo(ACCOUNT_ID);
        assertThat(messages.get(1)).extracting(EventRecordedMessage::id, EventRecordedMessage::labelToView).containsExactly("account-2", "Bruno Exemplo");
    }

    @Test
    void mustShowTheAuthorAsTheFirstAccountOfThePhrase() {
        final var hubtiEvent = hubtiEventCatalog.newTaskCompleted().by(ACCOUNT_ID, ACCOUNT_NAME).task("task-1", "Coletas", null)
                .in(SPACE_ID, SPACE_NAME).at(AT).build();

        assertThat(hubtiEvent.messages().toList().get(1))
                .extracting(EventRecordedMessage::order, EventRecordedMessage::type, EventRecordedMessage::id, EventRecordedMessage::labelToView)
                .containsExactly(1, AttributeType.ACCOUNT, ACCOUNT_ID, ACCOUNT_NAME);
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("eventsWithAMissingStep")
    void mustRefuseTheEventWithAMissingStepNamingIt(final Function<HubtiEventCatalog, HubtiEvent> event, final String message) {
        assertThatThrownBy(() -> event.apply(hubtiEventCatalog))
                .isInstanceOf(InvalidHubtiEventException.class)
                .hasMessage(message);
    }

    @Test
    void mustRefuseTheEventWhoseStepBreaksTheRulesOfTheActivities() {
        final var taskCompleted = hubtiEventCatalog.newTaskCompleted().by(ACCOUNT_ID, " ").task("task-1", "Coletas", null)
                .in(SPACE_ID, SPACE_NAME).at(AT);
        final var liked = hubtiEventCatalog.newLiked().by(ACCOUNT_ID, ACCOUNT_NAME).item("Spaces", "task", "task-1")
                .shownAs("a tarefa", "Coletas", null).at(AT);

        assertThatThrownBy(taskCompleted::build)
                .isInstanceOf(InvalidHubtiEventException.class)
                .hasMessageStartingWith("Invalid labelToView ' '");
        assertThatThrownBy(liked::build)
                .isInstanceOf(InvalidHubtiEventException.class)
                .hasMessageStartingWith("Invalid module 'Spaces'");
    }

    private static Stream<Arguments> eventsOfTheSpaces() {
        return Stream.of(
                Arguments.of(inTheSpace(catalog -> catalog.newMemberLinked().member(ACCOUNT_ID, ACCOUNT_NAME)), "spaces.member.linked",
                        "members", "#7E57C2", "Ana Exemplo chegou ao espaço 👋"),
                Arguments.of(inTheSpace(catalog -> catalog.newMemberUnlinked().member("account-2", "Bruno Exemplo").by(ACCOUNT_ID, ACCOUNT_NAME)),
                        "spaces.member.unlinked", "members", "#7E57C2", "Bruno Exemplo deixou o espaço"),
                Arguments.of(inTheSpace(catalog -> catalog.newLocationLinked().by(ACCOUNT_ID, ACCOUNT_NAME).location("location-1", "Foz do Iguaçu, Paraná")),
                        "spaces.location.linked", "topos", "#00897B", "Ana Exemplo levou o espaço para Foz do Iguaçu, Paraná 📍"),
                Arguments.of(inTheSpace(catalog -> catalog.newLocationUnlinked().by(ACCOUNT_ID, ACCOUNT_NAME).location("location-1", "Foz do Iguaçu")),
                        "spaces.location.unlinked", "topos", "#00897B", "Ana Exemplo tirou Foz do Iguaçu das localizações do espaço"),
                Arguments.of(inTheSpace(catalog -> catalog.newSpaceUpdated().by(ACCOUNT_ID, ACCOUNT_NAME)), "spaces.space.updated", "space", "#E91E63",
                        "Ana Exemplo deu uma renovada no espaço ✨"),
                Arguments.of(inTheSpace(catalog -> catalog.newTopicCreated().by(ACCOUNT_ID, ACCOUNT_NAME).topic("topic-1", "Mutirão", "/t/1")),
                        "spaces.topic.created", "forum", "#1478BE", "Ana Exemplo abriu o tópico Mutirão 💬"),
                Arguments.of(inTheSpace(catalog -> catalog.newTopicDeleted().by(ACCOUNT_ID, ACCOUNT_NAME).topic("topic-1", "Mutirão", null)),
                        "spaces.topic.deleted", "forum", "#1478BE", "Ana Exemplo excluiu o tópico Mutirão"),
                Arguments.of(inTheSpace(catalog -> catalog.newMessageSent().by(ACCOUNT_ID, ACCOUNT_NAME).topic("topic-1", "Mutirão", "/t/1")),
                        "spaces.message.sent", "forum", "#1478BE", "Ana Exemplo comentou no tópico Mutirão"),
                Arguments.of(inTheSpace(catalog -> catalog.newFolderCreated().by(ACCOUNT_ID, ACCOUNT_NAME).folder("folder-1", "Fotos", "/f/1")),
                        "spaces.folder.created", "files", "#EF8A17", "Ana Exemplo criou a pasta Fotos"),
                Arguments.of(inTheSpace(catalog -> catalog.newFolderDeleted().by(ACCOUNT_ID, ACCOUNT_NAME).folder("folder-1", "Fotos", null)),
                        "spaces.folder.deleted", "files", "#EF8A17", "Ana Exemplo excluiu a pasta Fotos"),
                Arguments.of(inTheSpace(catalog -> catalog.newFileUploaded().by(ACCOUNT_ID, ACCOUNT_NAME).file("file-1", "Coletas.xlsx", "/a/1")),
                        "spaces.file.uploaded", "files", "#EF8A17", "Ana Exemplo compartilhou o arquivo Coletas.xlsx 📎"),
                Arguments.of(inTheSpace(catalog -> catalog.newFileDeleted().by(ACCOUNT_ID, ACCOUNT_NAME).file("file-1", "Coletas.xlsx", null)),
                        "spaces.file.deleted", "files", "#EF8A17", "Ana Exemplo excluiu o arquivo Coletas.xlsx"),
                Arguments.of(inTheSpace(catalog -> catalog.newTaskCreated().by(ACCOUNT_ID, ACCOUNT_NAME).task("task-1", "Coletas", "/k/1")),
                        "spaces.task.created", "tasks", "#3B8C2A", "Ana Exemplo criou a tarefa Coletas"),
                Arguments.of(inTheSpace(catalog -> catalog.newTaskUpdated().by(ACCOUNT_ID, ACCOUNT_NAME).task("task-1", "Coletas", "/k/1")),
                        "spaces.task.updated", "tasks", "#3B8C2A", "Ana Exemplo alterou a tarefa Coletas"),
                Arguments.of(inTheSpace(catalog -> catalog.newTaskDeleted().by(ACCOUNT_ID, ACCOUNT_NAME).task("task-1", "Coletas", null)),
                        "spaces.task.deleted", "tasks", "#3B8C2A", "Ana Exemplo excluiu a tarefa Coletas"),
                Arguments.of(inTheSpace(catalog -> catalog.newTaskCompleted().by(ACCOUNT_ID, ACCOUNT_NAME).task("task-1", "Coletas", "/k/1")),
                        "spaces.task.completed", "tasks", "#3B8C2A", "Ana Exemplo concluiu a tarefa Coletas 🎉"),
                Arguments.of(inTheSpace(catalog -> catalog.newTaskCommented().by(ACCOUNT_ID, ACCOUNT_NAME).task("task-1", "Coletas", "/k/1")),
                        "spaces.task.commented", "tasks", "#3B8C2A", "Ana Exemplo comentou na tarefa Coletas"),
                Arguments.of(inTheSpace(catalog -> catalog.newTaskStatusChanged().by(ACCOUNT_ID, ACCOUNT_NAME).task("task-1", "Coletas", "/k/1")
                        .to("para Em andamento")), "spaces.task.status-changed", "tasks", "#3B8C2A", "Ana Exemplo moveu a tarefa Coletas para Em andamento"));
    }

    private static Stream<Arguments> eventsWithAMissingStep() {
        return Stream.of(
                Arguments.of(event(catalog -> catalog.newTaskCompleted().task("task-1", "Coletas", null).in(SPACE_ID, SPACE_NAME).at(AT)),
                        "Invalid event 'spaces.task.completed': missing by(accountId, accountName), expected it before build()"),
                Arguments.of(event(catalog -> catalog.newFileUploaded().by(ACCOUNT_ID, ACCOUNT_NAME).file("file-1", "Coletas.xlsx", null).at(AT)),
                        "Invalid event 'spaces.file.uploaded': missing in(spaceId, spaceName), expected it before build()"),
                Arguments.of(event(catalog -> catalog.newSpaceUpdated().by(ACCOUNT_ID, ACCOUNT_NAME).in(SPACE_ID, SPACE_NAME)),
                        "Invalid event 'spaces.space.updated': missing at(occurredAt), expected it before build()"),
                Arguments.of(event(catalog -> catalog.newTopicCreated().by(ACCOUNT_ID, ACCOUNT_NAME).in(SPACE_ID, SPACE_NAME).at(AT)),
                        "Invalid event 'spaces.topic.created': missing topic(topicId, topicTitle, topicUrl), expected it before build()"),
                Arguments.of(event(catalog -> catalog.newMemberLinked().by(ACCOUNT_ID, ACCOUNT_NAME).in(SPACE_ID, SPACE_NAME).at(AT)),
                        "Invalid event 'spaces.member.linked': missing member(accountId, accountName), expected it before build()"),
                Arguments.of(event(catalog -> catalog.newLocationLinked().by(ACCOUNT_ID, ACCOUNT_NAME).in(SPACE_ID, SPACE_NAME).at(AT)),
                        "Invalid event 'spaces.location.linked': missing location(locationId, locationName), expected it before build()"),
                Arguments.of(event(catalog -> catalog.newTaskStatusChanged().by(ACCOUNT_ID, ACCOUNT_NAME).task("task-1", "Coletas", null)
                                .in(SPACE_ID, SPACE_NAME).at(AT)),
                        "Invalid event 'spaces.task.status-changed': missing to(statusSentence), expected it before build()"),
                Arguments.of(event(catalog -> catalog.newTaskStatusChanged().by(ACCOUNT_ID, ACCOUNT_NAME).to("para Feito").in(SPACE_ID, SPACE_NAME).at(AT)),
                        "Invalid event 'spaces.task.status-changed': missing task(taskId, taskName, taskUrl), expected it before build()"),
                Arguments.of(liked(catalog -> catalog.newLiked().item("spaces", "task", "task-1").shownAs("a tarefa", "Coletas", null).at(AT)),
                        "Invalid event '<module>.<objectType>.reacted': missing by(accountId, accountName), expected it before build()"),
                Arguments.of(liked(catalog -> catalog.newLiked().by(ACCOUNT_ID, ACCOUNT_NAME).shownAs("a tarefa", "Coletas", null).at(AT)),
                        "Invalid event '<module>.<objectType>.reacted': missing item(module, objectType, objectId), expected it before build()"),
                Arguments.of(liked(catalog -> catalog.newLiked().by(ACCOUNT_ID, ACCOUNT_NAME).item("spaces", "task", "task-1").at(AT)),
                        "Invalid event '<module>.<objectType>.reacted': missing shownAs(objectSentence, objectName, objectUrl), expected it before build()"),
                Arguments.of(liked(catalog -> catalog.newLiked().by(ACCOUNT_ID, ACCOUNT_NAME).item("spaces", "task", "task-1")
                                .shownAs("a tarefa", "Coletas", null)),
                        "Invalid event '<module>.<objectType>.reacted': missing at(occurredAt), expected it before build()"));
    }

    private static <B extends SpaceEventBuilder<B>> Function<HubtiEventCatalog, HubtiEvent> inTheSpace(final Function<HubtiEventCatalog, B> event) {
        return catalog -> event.apply(catalog).in(SPACE_ID, SPACE_NAME).at(AT).build();
    }

    private static <B extends SpaceEventBuilder<B>> Function<HubtiEventCatalog, HubtiEvent> event(final Function<HubtiEventCatalog, B> event) {
        return catalog -> event.apply(catalog).build();
    }

    private static Function<HubtiEventCatalog, HubtiEvent> liked(final Function<HubtiEventCatalog, LikedEventBuilder> event) {
        return catalog -> event.apply(catalog).build();
    }

    private static String phraseOf(final List<EventRecordedMessage> messages) {
        var phrase = messages.getFirst().formatter();
        final var labels = messages.stream()
                .filter(EventRecordedMessage::isAnAttribute)
                .filter(message -> Objects.nonNull(message.order()))
                .sorted(Comparator.comparing(EventRecordedMessage::order))
                .map(EventRecordedMessage::labelToView)
                .toList();
        for (final var label : labels) {
            phrase = phrase.replaceFirst("%s", Matcher.quoteReplacement(label));
        }
        return phrase;
    }
}
