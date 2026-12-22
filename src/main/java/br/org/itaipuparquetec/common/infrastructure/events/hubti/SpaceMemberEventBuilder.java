package br.org.itaipuparquetec.common.infrastructure.events.hubti;

/**
 * Event of the Spaces about the member who arrived at or left the space (spaces.member.linked, spaces.member.unlinked):
 * {@code member}, {@code in} and {@code at} are required. The member is attribute 1; {@code by} is who did the action
 * and, when not informed, is the member.
 */
public final class SpaceMemberEventBuilder extends SpaceEventBuilder<SpaceMemberEventBuilder> {

    private String memberId;
    private String memberName;

    SpaceMemberEventBuilder(final HubtiEvent.Builder builder, final SpaceEventDefinition spaceEventDefinition) {
        super(builder, spaceEventDefinition);
    }

    /**
     * The member: the id of the account in the Groups and its name at the moment of the event.
     */
    public SpaceMemberEventBuilder member(final String accountId, final String accountName) {
        this.memberId = accountId;
        this.memberName = accountName;
        return this;
    }

    @Override
    SpaceMemberEventBuilder self() {
        return this;
    }

    @Override
    void requireTheStepsOfTheEvent() {
        requireTheStep("member(accountId, accountName)", memberId);
    }

    @Override
    String authorIdOfTheEvent() {
        final var authorId = super.authorIdOfTheEvent();
        return authorId == null ? memberId : authorId;
    }

    @Override
    String firstAccountId() {
        return memberId;
    }

    @Override
    String firstAccountName() {
        return memberName;
    }
}
