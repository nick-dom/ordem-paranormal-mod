package br.com.ordemparanormal.common.weapon;

import br.com.ordemparanormal.OrdemParanormal;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registro de todos os itens e blocos do Capítulo 3 + blocos de mesa de mesa (Baú da Ordem,
 * Bancada de Modificações, Bloco de Pista).
 */
public final class OPItems {
    private OPItems() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(OrdemParanormal.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(OrdemParanormal.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, OrdemParanormal.MODID);

    // ---------- Armas corpo a corpo ----------
    public static final DeferredItem<Item> FACA = melee("faca");
    public static final DeferredItem<Item> PUNHAL = melee("punhal");
    public static final DeferredItem<Item> BASTAO = melee("bastao");
    public static final DeferredItem<Item> MARTELO = melee("martelo");
    public static final DeferredItem<Item> MACHETE = melee("machete");
    public static final DeferredItem<Item> LANCA = melee("lanca");
    public static final DeferredItem<Item> CAJADO = melee("cajado");
    public static final DeferredItem<Item> KATANA = melee("katana");
    public static final DeferredItem<Item> MACHADO = melee("machado");
    public static final DeferredItem<Item> MONTANTE = melee("montante");
    public static final DeferredItem<Item> MOTOSSERRA = melee("motosserra");

    // ---------- Armas de fogo ----------
    public static final DeferredItem<Item> PISTOLA = gun("pistola");
    public static final DeferredItem<Item> REVOLVER = gun("revolver");
    public static final DeferredItem<Item> SUBMETRALHADORA = gun("submetralhadora");
    public static final DeferredItem<Item> ESPINGARDA = gun("espingarda");
    public static final DeferredItem<Item> FUZIL_DE_CACA = gun("fuzil_de_caca");
    public static final DeferredItem<Item> FUZIL_DE_ASSALTO = gun("fuzil_de_assalto");
    public static final DeferredItem<Item> ARCO_COMPOSTO = gun("arco_composto");

    // ---------- Munições ----------
    public static final DeferredItem<Item> BALAS_LEVES = ammo("balas_leves", "Balas Leves/Curtas");
    public static final DeferredItem<Item> BALAS_PESADAS = ammo("balas_pesadas", "Balas Pesadas/Longas");
    public static final DeferredItem<Item> CARTUCHOS = ammo("cartuchos", "Cartuchos");
    public static final DeferredItem<Item> FLECHAS = ammo("flechas", "Flechas");

    // ---------- Proteções ----------
    public static final DeferredItem<Item> PROTECAO_LEVE = ITEMS.register("protecao_leve",
            () -> new ProtecaoItem(5, 2, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> PROTECAO_PESADA = ITEMS.register("protecao_pesada",
            () -> new ProtecaoItem(10, 5, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> ESCUDO = ITEMS.register("escudo_op",
            () -> new ProtecaoItem(2, 2, new Item.Properties().stacksTo(1)));

    // ---------- Utilitários ----------
    public static final DeferredItem<Item> CICATRIZANTE = ITEMS.register("cicatrizante",
            () -> new OPUtilItem(OPUtilItem.Kind.CICATRIZANTE, new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> GRIMORIO = ITEMS.register("grimorio",
            () -> new br.com.ordemparanormal.common.GrimorioItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    // ---------- Manual & consumíveis de suporte ----------
    public static final DeferredItem<Item> MANUAL_AGENTE = ITEMS.register("manual_agente",
            () -> new ManualAgenteItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> BANDAGEM = ITEMS.register("bandagem",
            () -> new OPUtilItem(OPUtilItem.Kind.BANDAGEM, new Item.Properties().stacksTo(16)));

    /** Frascos Elementais: consumidos ao conjurar ritual do mesmo elemento (-2 PE). */
    public static final DeferredItem<Item> FRASCO_SANGUE = frasco("sangue");
    public static final DeferredItem<Item> FRASCO_MORTE = frasco("morte");
    public static final DeferredItem<Item> FRASCO_CONHECIMENTO = frasco("conhecimento");
    public static final DeferredItem<Item> FRASCO_ENERGIA = frasco("energia");

    // ---------- Investigação (Cap. 4) ----------
    public static final DeferredItem<Item> LANTERNA_UV = ITEMS.register("lanterna_uv",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> DOSSIE = ITEMS.register("dossie",
            () -> new br.com.ordemparanormal.common.invest.DossieItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> KIT_INVESTIGACAO = ITEMS.register("kit_investigacao",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> LUPA_PERITO = ITEMS.register("lupa_perito",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> RADIO_COMUNICADOR = ITEMS.register("radio_comunicador",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> GRANADA_FRAG = ITEMS.register("granada_fragmentacao",
            () -> new OPUtilItem(OPUtilItem.Kind.GRANADA_FRAG, new Item.Properties().stacksTo(8)));
    public static final DeferredItem<Item> GRANADA_FUMACA = ITEMS.register("granada_fumaca",
            () -> new OPUtilItem(OPUtilItem.Kind.GRANADA_FUMACA, new Item.Properties().stacksTo(8)));
    public static final DeferredItem<Item> GRANADA_INCENDIARIA = ITEMS.register("granada_incendiaria",
            () -> new OPUtilItem(OPUtilItem.Kind.GRANADA_INCENDIARIA, new Item.Properties().stacksTo(8)));
    public static final DeferredItem<Item> GRANADA_ATORDOAMENTO = ITEMS.register("granada_atordoamento",
            () -> new OPUtilItem(OPUtilItem.Kind.GRANADA_ATORDOAMENTO, new Item.Properties().stacksTo(8)));

    // ---------- Modificações (itens aplicáveis na Bancada) ----------
    public static final DeferredItem<Item> MOD_CERTEIRA = modItem("mod_certeira");
    public static final DeferredItem<Item> MOD_CRUEL = modItem("mod_cruel");
    public static final DeferredItem<Item> MOD_PERIGOSA = modItem("mod_perigosa");
    public static final DeferredItem<Item> MOD_DISCRETA = modItem("mod_discreta");
    public static final DeferredItem<Item> MOD_MIRA_LASER = modItem("mod_mira_laser");
    public static final DeferredItem<Item> MOD_SILENCIADOR = modItem("mod_silenciador");
    public static final DeferredItem<Item> MOD_CALIBRE_GROSSO = modItem("mod_calibre_grosso");
    public static final DeferredItem<Item> MOD_REFORCADA = modItem("mod_reforcada");

    // ---------- Blocos ----------
    public static final DeferredBlock<Block> BAU_DA_ORDEM = BLOCKS.registerBlock("bau_da_ordem",
            props -> new br.com.ordemparanormal.common.blocks.BauDaOrdemBlock(props),
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .strength(2.5f).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> BANCADA_MODS = BLOCKS.registerBlock("bancada_modificacoes",
            props -> new br.com.ordemparanormal.common.blocks.BancadaModBlock(props),
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(2.5f));
    public static final DeferredBlock<Block> PISTA = BLOCKS.registerBlock("pista",
            props -> new br.com.ordemparanormal.common.blocks.PistaBlock(props),
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(1.0f));

    // ---------- Catalisadores elementais (rituais, Cap. 3) ----------
    public static final DeferredBlock<Block> CATALISADOR_SANGUE = catalisador("sangue");
    public static final DeferredBlock<Block> CATALISADOR_MORTE = catalisador("morte");
    public static final DeferredBlock<Block> CATALISADOR_CONHECIMENTO = catalisador("conhecimento");
    public static final DeferredBlock<Block> CATALISADOR_ENERGIA = catalisador("energia");
    // Medo não tem catalisador: é invocado, não contido (lore).

    public static final DeferredBlock<Block> BANCADA_AMALDICAOADA = BLOCKS.registerBlock("bancada_amaldicoada",
            props -> new br.com.ordemparanormal.common.blocks.BancadaAmaldicoadaBlock(props),
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .strength(2.5f).requiresCorrectToolForDrops());

    // Itens de bloco
    public static final DeferredItem<BlockItem> BAU_DA_ORDEM_ITEM =
            ITEMS.registerSimpleBlockItem(BAU_DA_ORDEM);
    public static final DeferredItem<BlockItem> BANCADA_MODS_ITEM =
            ITEMS.registerSimpleBlockItem(BANCADA_MODS);
    public static final DeferredItem<BlockItem> PISTA_ITEM =
            ITEMS.registerSimpleBlockItem(PISTA);

    public static final DeferredItem<BlockItem> CATALISADOR_SANGUE_ITEM = ITEMS.registerSimpleBlockItem(CATALISADOR_SANGUE);
    public static final DeferredItem<BlockItem> CATALISADOR_MORTE_ITEM = ITEMS.registerSimpleBlockItem(CATALISADOR_MORTE);
    public static final DeferredItem<BlockItem> CATALISADOR_CONHECIMENTO_ITEM = ITEMS.registerSimpleBlockItem(CATALISADOR_CONHECIMENTO);
    public static final DeferredItem<BlockItem> CATALISADOR_ENERGIA_ITEM = ITEMS.registerSimpleBlockItem(CATALISADOR_ENERGIA);
    public static final DeferredItem<BlockItem> BANCADA_AMALDICAOADA_ITEM = ITEMS.registerSimpleBlockItem(BANCADA_AMALDICAOADA);

    // ---------- Creative Tab ----------
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("principal",
            () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.literal("§4Ordem Paranormal RPG"))
                    .icon(() -> new ItemStack(KATANA.get()))
                    .displayItems((params, output) -> {
                        ITEMS.getEntries().forEach(e -> output.accept(e.get()));
                    })
                    .build());

    private static DeferredItem<Item> melee(String id) {
        return ITEMS.register(id, () -> new OPMeleeWeaponItem(WeaponStats.get(id),
                new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    }

    private static DeferredItem<Item> gun(String id) {
        // Capacidades de carregador (Recarga com tecla R); 0 = consome munição direto
        int mag = switch (id) {
            case "pistola" -> 12;
            case "revolver" -> 6;
            case "submetralhadora" -> 30;
            case "espingarda" -> 6;
            case "fuzil_de_caca" -> 5;
            case "fuzil_de_assalto" -> 30;
            default -> 0; // arco_composto
        };
        return ITEMS.register(id, () -> new OPGunItem(WeaponStats.get(id),
                new Item.Properties().stacksTo(1).rarity(Rarity.RARE), mag));
    }

    private static DeferredItem<Item> ammo(String id, String nome) {
        return ITEMS.register(id, () -> new OPAmmoItem(id, nome, new Item.Properties().stacksTo(64)));
    }

    private static DeferredItem<Item> modItem(String id) {
        return ITEMS.register(id, () -> new Item(new Item.Properties().stacksTo(8).rarity(Rarity.UNCOMMON)));
    }

    private static DeferredItem<Item> frasco(String elemento) {
        return ITEMS.register("frasco_elemental_" + elemento,
                () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    }

    private static DeferredBlock<Block> catalisador(String elemento) {
        return BLOCKS.registerBlock("catalisador_" + elemento,
                props -> new br.com.ordemparanormal.common.blocks.CatalisadorElementalBlock(
                        elemento.toUpperCase(java.util.Locale.ROOT), props),
                net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(3.0f));
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        TABS.register(modBus);
        br.com.ordemparanormal.common.blocks.OPBlockEntities.register(modBus);
    }
}
