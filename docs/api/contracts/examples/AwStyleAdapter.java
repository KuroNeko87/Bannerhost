import com.kuroneko87.bannerhost.api.*;
import com.kuroneko87.bannerhost.api.formation.FormationMember;
import com.kuroneko87.bannerhost.api.order.*;
import com.kuroneko87.bannerhost.api.unit.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import java.util.*;

/**
 * What a separate mod between Bannerhost and Ancient Warfare would contain. It knows only the public interfaces of both.
 * HiredPeople is written down here as it is there today. HiredOrders does not exist: it is what would be missing.
 */
final class AwStyleAdapter<T extends PathfinderMob> implements UnitAdapter<T>, PersonSource<T>, FormationMember<T> {
    interface HiredPeople {
        Optional<UUID> personOf(Entity e); Optional<LivingEntity> find(MinecraftServer s, UUID person); Optional<UUID> ownerOf(Entity e); boolean mayCommand(Entity e, Player p);
    }
    interface HiredOrders {
        enum Answer { ON_IT, OWN_NEEDS_FIRST, REFUSED, OTHER_TASK, TARGET_DEAD }
        boolean soldier(Entity e); boolean attacks(Entity e); boolean shoots(Entity e);
        /** One seat for orders from outside. A new one replaces the one before, the baton empties it. */
        Answer give(Entity e, UUID order, @Nullable Vec3 post, @Nullable UUID follow, @Nullable UUID attack, boolean atOnce);
        Answer ask(Entity e, UUID order); void place(Entity e, @Nullable Vec3 place, boolean stay); 
        /** Does nothing if he has another order by now. */
        void clear(Entity e, UUID order);
    }
    private final HiredPeople people; private final HiredOrders orders;
    private AwStyleAdapter(HiredPeople p, HiredOrders o) { people = p; orders = o; }
    static <T extends PathfinderMob> void register(RegisterUnitsEvent e, EntityType<T> soldiers, HiredPeople p, HiredOrders o) {
        var a = new AwStyleAdapter<T>(p, o); e.unit(ResourceLocation.fromNamespaceAndPath("bannerhost_ancientwarfare", "soldier"), soldiers, a).person(a).formation(a);
    }
    private static OrderStatus say(HiredOrders.Answer a) {
        return switch (a) {
            case ON_IT -> OrderStatus.ACTIVE; case TARGET_DEAD -> OrderStatus.DONE;
            case OWN_NEEDS_FIRST -> OrderStatus.suspended(text("needs")); case REFUSED -> OrderStatus.rejected(text("refused")); case OTHER_TASK -> OrderStatus.revoked(text("baton"));
        };
    }
    private static Component text(String key) { return Component.translatable("bannerhost_ancientwarfare." + key); }

    @Override public boolean eligible(T s) { return orders.soldier(s); }
    @Override public UUID owner(T s) { return people.ownerOf(s).orElse(null); }
    @Override public boolean mayCommand(T s, ServerPlayer p, boolean lent) { return people.mayCommand(s, p); }
    @Override public Set<ResourceLocation> orders(T s) { return orders.attacks(s) ? Set.of(MilitaryOrder.FOLLOW, MilitaryOrder.GUARD, MilitaryOrder.ATTACK) : Set.of(MilitaryOrder.FOLLOW, MilitaryOrder.GUARD); }
    @Override public OrderStatus offer(T s, MilitaryOrder o) { return say(orders.give(s, o.id(), o.post() == null ? null : o.post().pos().getBottomCenter(), o.leader(), o.target(), o.urgency() == MilitaryOrder.Urgency.AT_ONCE)); }
    @Override public OrderStatus check(T s, MilitaryOrder o) { return say(orders.ask(s, o.id())); }
    @Override public void release(T s, MilitaryOrder o, Release why) { orders.clear(s, o.id()); }

    @Override public UUID personOf(T s) { return people.personOf(s).orElse(null); }
    @SuppressWarnings("unchecked") @Override public T bodyOf(MinecraftServer server, UUID person) { return (T) people.find(server, person).orElse(null); }

    @Override public Shape shape(T s) { return new Shape(orders.shoots(s) ? Role.RANGED : Role.MELEE, 1.5); }
    @Override public void place(T s, Vec3 at, Vec3 facing, boolean hold) { orders.place(s, at, hold); }
    @Override public void leave(T s) { orders.place(s, null, false); }
}
