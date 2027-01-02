package dev.two.slender.map.builders.instituto;

import dev.two.slender.map.Ambience;
import dev.two.slender.map.ArenaMap;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.Builder;
import dev.two.slender.map.Loc;
import dev.two.slender.map.PageSpot;
import dev.two.slender.map.PhaseMap;
import dev.two.slender.map.Zone;
import dev.two.slender.map.gen.FloorPlan;
import dev.two.slender.map.schem.Schematic;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.bukkit.Material;

/** Una fase de la Noche del instituto: su propia copia del recinto, cerrada y con su agua. */
public final class InstitutoSection implements PhaseMap {
    private static final int TOP = 40;
    private static final int PAGE_LIGHT = 8;
    private final InstitutoSections.Section s;
    private final int[] floor;

    InstitutoSection(InstitutoSections.Section s, int[] floor) {
        this.s = s;
        this.floor = floor;
    }

    InstitutoSections.Section section() {
        return this.s;
    }

    @Override
    public String id() {
        return this.s.id();
    }

    @Override
    public String displayName() {
        return "Instituto: " + this.s.name();
    }

    @Override
    public Material icon() {
        Material m = Material.matchMaterial(this.s.icon());
        return m != null ? m : Material.BELL;
    }

    @Override
    public int radius() {
        return 232;
    }

    @Override
    public BlockPos origin(int index) {
        return new BlockPos(1000 * (this.s.phase() - 1), 64, 12000);
    }

    @Override
    public Zone clearBox() {
        return Zone.of(new BlockPos(-202, -8, -220), new BlockPos(200, 42, 230));
    }

    private BlockPos toWorld(int x, int y, int z) {
        BlockPos o = this.origin(0);
        return new BlockPos(o.x() + InstitutoLayout.SHIFT_X + x, o.y() + InstitutoLayout.SHIFT_Y + y, o.z() + InstitutoLayout.SHIFT_Z + z);
    }

    /** ¿Puede aparecer Slender ahí? Solo en suelo al que llegan los jugadores. */
    public boolean slenderCanStand(int wx, int wy, int wz) {
        BlockPos o = this.toWorld(0, 0, 0);
        int i = FloorTable.index(wx - o.x(), wy - o.y(), wz - o.z());
        return this.floor.length == 0 || i >= 0 && Arrays.binarySearch(this.floor, i) >= 0;
    }

    @Override
    public BlockPos altarWorld() {
        BlockPos a = this.s.altar();
        return this.toWorld(a.x(), a.y(), a.z());
    }

    @Override
    public int floorCount() {
        return this.floor.length;
    }

    @Override
    public BlockPos floorWorld(int i) {
        int c = this.floor[i];
        return this.toWorld(FloorTable.x(c), FloorTable.y(c), FloorTable.z(c));
    }

    @Override
    public List<BlockPos> spawnCellsWorld() {
        return Arrays.stream(this.s.spawns()).map(p -> this.toWorld(p[0], p[1], p[2])).toList();
    }

    @Override
    public boolean flooded() {
        return this.s.water() > 0;
    }

    private boolean last() {
        return this.s.phase() == 5;
    }

    @Override
    public List<List<BlockPos>> houses() {
        return !this.last() ? List.of() : IntStream.range(0, SunkenVillage.HOUSES.size())
                .mapToObj(i -> Stream.of(SunkenVillage.lamps(i), SunkenVillage.skylights(i), List.of(SunkenVillage.chimney(i))).flatMap(List::stream)
                        .map(p -> this.toWorld(p.x(), p.y(), p.z())).toList()).toList();
    }

    @Override
    public BlockPos bell() {
        BlockPos b = SunkenVillage.BELL;
        return this.last() ? this.toWorld(b.x(), b.y(), b.z()) : null;
    }

    @Override
    public List<BlockPos> plates() {
        return this.last() ? RoomsA3.SEATS.stream().map(c -> this.toWorld(c[0], RoomsA3.PLATES, c[1])).toList() : List.of();
    }

    /** Los planos del recinto en esta fase: en la última, el A tiene también sus plantas altas. */
    private Map<String, FloorPlan> plans() {
        Map<String, FloorPlan> plans = Campus.plans();
        if (this.last()) {
            plans.put("A", UpperA.plan());
        }
        return plans;
    }

    @Override
    public ArenaMap build(Builder builder, String world, long seed) {
        Builder b = builder.shifted(InstitutoLayout.SHIFT_X, InstitutoLayout.SHIFT_Y, InstitutoLayout.SHIFT_Z);
        Map<String, FloorPlan> plans = this.plans();
        Schematic school = Campus.paint(b, plans);
        InstitutoSeals.close(b, this.s, school);
        for (BlockPos g : this.s.gate()) {
            b.set(g.x(), g.y(), g.z(), this.s.gateBlock());
        }
        List<PageSpot> pages = new ArrayList<>();
        for (PageSpot p : this.s.pages()) {
            b.set(p.pos().x(), p.pos().y(), p.pos().z(), Material.AIR);
            // un poco de luz invisible encima, como en Hogwarts: en muchas aulas la lámpara más cercana está fundida
            b.set(p.pos().x(), p.pos().y() + 1, p.pos().z(), "light[level=" + PAGE_LIGHT + "]");
            pages.add(b.page(p.pos().x(), p.pos().y(), p.pos().z(), p.facing(), p.label()));
        }
        for (int[] p : this.s.batteries()) {
            b.air(p[0], p[1], p[2], p[0], p[1] + 1, p[2]);   // que no la tape la hierba
        }
        List<Loc> spawns = Arrays.stream(this.s.spawns()).map(p -> b.loc(p[0], p[1], p[2], p[3])).toList();
        int[] bd = this.s.bounds();
        // ArenaMap.fallY() = min(min.y, origin.y - 12), y origin solo se usa para eso: con esta sale la altura de la fase
        int low = this.s.low();
        Ambience ambience = InstitutoLayout.ambience(school, plans).offset(b.ox, b.oy, b.oz);
        return new ArenaMap(this.id(), this.displayName(), world, b.abs(InstitutoLayout.SHIFT_X, low + 12, InstitutoLayout.SHIFT_Z), b.abs(bd[0], low, bd[1]),
                b.abs(bd[2], TOP, bd[3]), spawns.get(0), spawns, pages, Arrays.stream(this.s.batteries()).map(p -> b.abs(p[0], p[1], p[2])).toList(),
                this.s.gate().stream().map(p -> b.abs(p.x(), p.y(), p.z())).toList(), this.s.gateBlock(), at(b, this.s.exit().min()), at(b, this.s.exit().max()), seed, ambience);
    }

    private static BlockPos at(Builder b, BlockPos p) {
        return b.abs(p.x(), p.y(), p.z());
    }
}
