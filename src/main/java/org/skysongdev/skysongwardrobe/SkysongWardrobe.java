package org.skysongdev.skysongwardrobe;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.plugin.java.JavaPlugin;
import org.skysongdev.skysongitems.api.SkysongItemsApi;
import org.skysongdev.skysongwardrobe.apiimpl.CloseActions;
import org.skysongdev.skysongwardrobe.apiimpl.NpcHooks;
import org.skysongdev.skysongwardrobe.apiimpl.RenderEvents;
import org.skysongdev.skysongwardrobe.apiimpl.SkysongWardrobeApiImpl;
import org.skysongdev.skysongwardrobe.citizens.CitizensHook;
import org.skysongdev.skysongwardrobe.baseskin.ActiveCharacters;
import org.skysongdev.skysongwardrobe.baseskin.BaseSkinChanger;
import org.skysongdev.skysongwardrobe.baseskin.BaseSkinEditor;
import org.skysongdev.skysongwardrobe.baseskin.BaseSkinRepository;
import org.skysongdev.skysongwardrobe.baseskin.BaseSkinSessionListener;
import org.skysongdev.skysongwardrobe.baseskin.BaseSkinTextures;
import org.skysongdev.skysongwardrobe.baseskin.CharacterBaseSkins;
import org.skysongdev.skysongwardrobe.commands.ApplyCommand;
import org.skysongdev.skysongwardrobe.commands.BaseSkinCommand;
import org.skysongdev.skysongwardrobe.commands.DeleteCommand;
import org.skysongdev.skysongwardrobe.commands.EditCommand;
import org.skysongdev.skysongwardrobe.commands.GalleryCommand;
import org.skysongdev.skysongwardrobe.commands.ReloadCommand;
import org.skysongdev.skysongwardrobe.commands.StorageImportCommand;
import org.skysongdev.skysongwardrobe.commands.SubCommand;
import org.skysongdev.skysongwardrobe.commands.UnapplyCommand;
import org.skysongdev.skysongwardrobe.commands.UploadCommand;
import org.skysongdev.skysongwardrobe.commands.WardrobeCommand;
import org.skysongdev.skysongwardrobe.commands.WardrobeCommands;
import org.skysongdev.skysongwardrobe.config.PluginConfiguration;
import org.skysongdev.skysongwardrobe.config.WardrobeSettings;
import org.skysongdev.skysongwardrobe.download.PublicAddressPolicy;
import org.skysongdev.skysongwardrobe.download.SkinDownloader;
import org.skysongdev.skysongwardrobe.download.SkinSource;
import org.skysongdev.skysongwardrobe.gallery.DeletedSkinArchive;
import org.skysongdev.skysongwardrobe.gallery.GalleryFolderListener;
import org.skysongdev.skysongwardrobe.gallery.GalleryFolders;
import org.skysongdev.skysongwardrobe.gallery.GalleryRepository;
import org.skysongdev.skysongwardrobe.gallery.MojangNameLookup;
import org.skysongdev.skysongwardrobe.gallery.SkinUploader;
import org.skysongdev.skysongwardrobe.items.ItemTagGateway;
import org.skysongdev.skysongwardrobe.items.SkysongItemsTagGateway;
import org.skysongdev.skysongwardrobe.items.TagRegistrationListener;
import org.skysongdev.skysongwardrobe.mannequin.MannequinAccess;
import org.skysongdev.skysongwardrobe.mannequin.MannequinBodies;
import org.skysongdev.skysongwardrobe.mannequin.MannequinBreakListener;
import org.skysongdev.skysongwardrobe.mannequin.MannequinBreaker;
import org.skysongdev.skysongwardrobe.mannequin.MannequinInteractListener;
import org.skysongdev.skysongwardrobe.mannequin.MannequinOpener;
import org.skysongdev.skysongwardrobe.mannequin.MannequinMarker;
import org.skysongdev.skysongwardrobe.mannequin.MannequinPlaceListener;
import org.skysongdev.skysongwardrobe.mannequin.MannequinPlacer;
import org.skysongdev.skysongwardrobe.mannequin.MannequinRenderTrigger;
import org.skysongdev.skysongwardrobe.mannequin.MannequinRenderer;
import org.skysongdev.skysongwardrobe.mannequin.MannequinRepository;
import org.skysongdev.skysongwardrobe.mannequin.MannequinSkinApplier;
import org.skysongdev.skysongwardrobe.mannequin.OrphanMannequinListener;
import org.skysongdev.skysongwardrobe.mannequin.OwnerAccess;
import org.skysongdev.skysongwardrobe.mannequin.PaperMannequinBodies;
import org.skysongdev.skysongwardrobe.mannequin.PoseBodies;
import org.skysongdev.skysongwardrobe.mannequin.PoseButtons;
import org.skysongdev.skysongwardrobe.mannequin.ScoreboardPoseBodies;
import org.skysongdev.skysongwardrobe.mannequin.MannequinSpawnGuard;
import org.skysongdev.skysongwardrobe.mannequin.PaperMannequinSpawner;
import org.skysongdev.skysongwardrobe.npc.NpcArchive;
import org.skysongdev.skysongwardrobe.npc.NpcRepository;
import org.skysongdev.skysongwardrobe.npc.NpcWardrobes;
import org.skysongdev.skysongwardrobe.menu.MenuListener;
import org.skysongdev.skysongwardrobe.prompt.DialogConfirmationPrompt;
import org.skysongdev.skysongwardrobe.render.ArmorRenderTrigger;
import org.skysongdev.skysongwardrobe.render.BaseSkins;
import org.skysongdev.skysongwardrobe.render.ConfiguredSigner;
import org.skysongdev.skysongwardrobe.render.HttpImageFetcher;
import org.skysongdev.skysongwardrobe.render.LayerResolver;
import org.skysongdev.skysongwardrobe.render.MineSkinSigner;
import org.skysongdev.skysongwardrobe.render.OutfitRenderer;
import org.skysongdev.skysongwardrobe.render.RenderQueue;
import org.skysongdev.skysongwardrobe.render.RenderRouter;
import org.skysongdev.skysongwardrobe.render.RenderTrigger;
import org.skysongdev.skysongwardrobe.render.RetryBackoff;
import org.skysongdev.skysongwardrobe.render.SkinApplier;
import org.skysongdev.skysongwardrobe.render.SkinRenderer;
import org.skysongdev.skysongwardrobe.render.TextureCache;
import org.skysongdev.skysongwardrobe.storage.AsyncWriter;
import org.skysongdev.skysongwardrobe.storage.StorageBackend;
import org.skysongdev.skysongwardrobe.storage.StorageStartup;
import org.skysongdev.skysongwardrobe.render.WearerKind;
import org.skysongdev.skysongwardrobe.scheduling.BukkitTaskRunner;
import org.skysongdev.skysongwardrobe.stats.SkysongStatsHook;
import org.skysongdev.skysongwardrobe.wardrobe.WardrobeEditor;
import org.skysongdev.skysongwardrobe.wardrobe.WardrobeKinds;
import org.skysongdev.skysongwardrobe.wardrobe.WardrobeMenuListener;
import org.skysongdev.skysongwardrobe.wardrobe.WardrobeOpener;
import org.skysongdev.skysongwardrobe.worldguard.RegionAccess;
import org.skysongdev.skysongwardrobe.worldguard.WorldGuardRegionRules;
import org.skysongdev.skysongwardrobe.wardrobe.WardrobeKind;
import org.skysongdev.skysongwardrobe.wardrobe.WardrobeRepository;
import org.skysongdev.skysongwardrobe.wardrobe.WardrobeSessionListener;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Entry point of SkysongWardrobe. It only builds and wires the plugin's parts;
 * each feature lives in its own package and is registered here as it is added.
 *
 * <p>Not final, because MockBukkit loads the plugin in tests through a generated subclass.
 */
public class SkysongWardrobe extends JavaPlugin {
    private static final Duration NAME_LOOKUP_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration BASE_SKIN_TIMEOUT = Duration.ofSeconds(10);
    /** How long to wait after a MineSkin rate limit that doesn't say how long. */
    private static final Duration DEFAULT_RATE_LIMIT_WAIT = Duration.ofSeconds(30);
    /** How often the render queue checks for a job it may upload: once a second. */
    private static final long QUEUE_PERIOD_TICKS = 20;
    private static final String SKYSONG_STATS = "SkysongStats";
    private static final String CITIZENS = "Citizens";
    private static final String WORLD_GUARD = "WorldGuard";

    private PluginConfiguration configuration;
    private GalleryFolders galleryFolders;
    private GalleryRepository galleries;
    private WardrobeRepository wardrobes;
    private RenderQueue renderQueue;
    private MannequinRepository mannequins;
    private WardrobeRepository mannequinWardrobes;
    private MannequinMarker mannequinMarker;
    private MannequinBodies mannequinBodies;
    private boolean worldGuardFlags;
    private WardrobeKinds wardrobeKinds;
    private RenderRouter renderRouter;
    private TextureCache textureCache;
    private StorageBackend storage;
    private AsyncWriter storageWriter;
    private BaseSkinRepository baseSkins;
    private BaseSkinEditor baseSkinEditor;
    private BaseSkinTextures baseSkinTextures;
    private SkinRenderer skinRenderer;
    // Personal characters until the SkysongStats hook, if any, replaces it.
    private volatile ActiveCharacters activeCharacters = ActiveCharacters.PERSONAL;
    private NpcWardrobes npcWardrobes;
    private WardrobeOpener wardrobeOpener;
    private MannequinOpener mannequinOpener;
    private NpcHooks npcHooks;
    private SkysongWardrobeApiImpl api;

    /** WorldGuard is optional; its flags must be registered before it enables, so here. */
    @Override
    public void onLoad() {
        if (getServer().getPluginManager().getPlugin(WORLD_GUARD) == null) {
            return;
        }
        try {
            WorldGuardRegionRules.registerFlags(getLogger());
            worldGuardFlags = true;
        } catch (RuntimeException | LinkageError failed) {
            getLogger().log(Level.WARNING, "Could not add the mannequin flags to WorldGuard; only owners and staff"
                    + " may use mannequins.", failed);
        }
    }

    @Override
    public void onEnable() {
        configuration = new PluginConfiguration(this);
        configuration.reload();
        Optional<StorageBackend> opened = StorageStartup.open(configuration::storageSettings, getDataFolder().toPath(),
                Clock.systemUTC(), getLogger());
        if (opened.isEmpty()) {
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        storage = opened.get();
        storageWriter = AsyncWriter.background();
        if (!configuration.settings().hasMineSkinApiKey()) {
            getLogger().warning("No MineSkin API key in config.yml, so skins will not render.");
        }
        getServer().getPluginManager().registerEvents(new TagRegistrationListener(this, SkysongItemsApi::get), this);

        galleryFolders = new GalleryFolders(getDataFolder().toPath().resolve("skins"),
                new MojangNameLookup(NAME_LOOKUP_TIMEOUT), getLogger());
        try {
            galleryFolders.scan();
        } catch (IOException failed) {
            getLogger().log(Level.SEVERE, "Could not read the skins folder.", failed);
        }
        getServer().getPluginManager().registerEvents(new GalleryFolderListener(this, galleryFolders), this);
        galleries = new GalleryRepository(galleryFolders, getLogger());

        DeletedSkinArchive archive = new DeletedSkinArchive(getDataFolder().toPath().resolve("deleted"));
        Supplier<ItemTagGateway> itemTags = () -> new SkysongItemsTagGateway(SkysongItemsApi.get());
        SkinUploader uploader = new SkinUploader(galleries, archive, () -> downloader(configuration.settings(), getLogger()),
                new DialogConfirmationPrompt(), configuration, new BukkitTaskRunner(this), Clock.systemUTC(), getLogger());

        List<SubCommand> subCommands = new ArrayList<>(List.of(
                new ReloadCommand(configuration, this::resumeRendering),
                new StorageImportCommand(storage.importers(getDataFolder().toPath()), configuration,
                        new BukkitTaskRunner(this), getLogger()),
                new UploadCommand(uploader, configuration),
                new EditCommand(galleries, uploader, configuration, getLogger()),
                new DeleteCommand(galleries, archive, configuration, getLogger()),
                new GalleryCommand(galleries, configuration, getServer()),
                new ApplyCommand(galleries, itemTags, configuration, getServer()),
                new UnapplyCommand(itemTags, configuration)));
        baseSkins = new BaseSkinRepository(storage.baseSkins(), storageWriter);
        baseSkinEditor = new BaseSkinEditor(baseSkins, () -> activeCharacters, getServer(), new BukkitTaskRunner(this),
                player -> skinRenderer.render(player), () -> Optional.ofNullable(baseSkinTextures));
        subCommands.add(new BaseSkinCommand(new BaseSkinChanger(baseSkins, baseSkinEditor, configuration,
                new BaseSkinChanger.Parts(() -> activeCharacters, () -> downloader(configuration.settings(), getLogger()),
                        new DialogConfirmationPrompt(), new BukkitTaskRunner(this), Clock.systemUTC(), getLogger())),
                configuration, getServer()));
        getServer().getPluginManager().registerEvents(new MenuListener(), this);
        wardrobes = new WardrobeRepository(storage.wardrobes(WardrobeKind.PLAYER), storageWriter, getLogger());
        loadMannequins();
        wardrobeKinds = WardrobeKinds.of(wardrobes, mannequinWardrobes, getServer());
        wardrobeOpener = new WardrobeOpener(wardrobeKinds, itemTags, configuration, getServer());
        WardrobeCommand wardrobeCommand = new WardrobeCommand(wardrobeOpener, configuration, getServer());
        getServer().getPluginManager().registerEvents(new WardrobeMenuListener(wardrobeKinds, configuration, getServer(),
                getLogger()), this);
        getServer().getPluginManager().registerEvents(new WardrobeSessionListener(wardrobes, getServer(), getLogger()), this);
        OutfitRenderer outfits = startRendering(itemTags);
        startMannequins(itemTags, outfits);
        hookCitizens(outfits);
        npcWardrobes().ifPresent(npcs -> {
            npcHooks = new NpcHooks(CitizensHook.directory(), npcs.opener(wardrobeOpener), npcs.access());
            subCommands.add(npcs.command(npcHooks.directory(), npcHooks.opener(), itemTags));
        });
        WardrobeCommands commands = new WardrobeCommands(subCommands);
        hookSkysongStats();

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            commands.register(event.registrar());
            wardrobeCommand.register(event.registrar());
        });
        getServer().getPluginManager().registerEvents(new CloseActions(new BukkitTaskRunner(this)), this);
        RenderEvents renderEvents = new RenderEvents(getServer(), new BukkitTaskRunner(this));
        renderRouter.observe(renderEvents);
        outfits.observe(renderEvents);
        api = new SkysongWardrobeApiImpl(new SkysongWardrobeApiImpl.Parts(wardrobeOpener, mannequinOpener,
                new WardrobeEditor(wardrobeKinds, itemTags, configuration, getServer(), getLogger()), configuration,
                mannequins, new SkysongWardrobeApiImpl.BaseSkins(baseSkinEditor, baseSkinTextures, () -> activeCharacters,
                Clock.systemUTC(), getLogger())), () -> Optional.ofNullable(npcHooks), getServer());
        getServer().getPluginManager().registerEvents(api.npcRules(), this);
        api.register(getServer().getServicesManager(), this);
    }

    /** Owner and staff only, or WorldGuard's region flags first when WorldGuard is installed. */
    private MannequinAccess mannequinAccess() {
        MannequinAccess owners = new OwnerAccess(() -> configuration.settings().mannequins());
        if (!worldGuardFlags) {
            return owners;
        }
        getLogger().info("WorldGuard regions now decide who may place, use and break mannequins.");
        return new RegionAccess(new WorldGuardRegionRules(), owners, () -> configuration.settings().mannequins());
    }

    /** Reads every placed mannequin and their wardrobes, and clears out mannequins broken earlier. */
    private void loadMannequins() {
        mannequins = MannequinRepository.load(storage.mannequins(), getLogger());
        mannequinWardrobes = new WardrobeRepository(storage.wardrobes(WardrobeKind.MANNEQUIN), storageWriter, getLogger());
        mannequinMarker = new MannequinMarker(this);
        getServer().getPluginManager().registerEvents(
                new OrphanMannequinListener(mannequins, mannequinMarker, getLogger()), this);
    }

    /** Placing mannequins, and dressing and rendering them through the shared outfit renderer. */
    private void startMannequins(Supplier<ItemTagGateway> itemTags, OutfitRenderer outfits) {
        MannequinRenderer renderer = new MannequinRenderer(mannequins, mannequinWardrobes, configuration, outfits,
                mannequinBodies, new BukkitTaskRunner(this), getLogger());
        MannequinAccess access = mannequinAccess();
        MannequinSpawnGuard spawnGuard = new MannequinSpawnGuard();
        getServer().getPluginManager().registerEvents(spawnGuard, this);
        MannequinPlacer placer = new MannequinPlacer(mannequins, mannequinMarker, new PaperMannequinSpawner(spawnGuard), access,
                itemTags, configuration, mannequin -> renderer.render(mannequin.id()), getLogger());
        getServer().getPluginManager().registerEvents(new MannequinPlaceListener(placer, configuration::messages), this);
        getServer().getPluginManager().registerEvents(new MannequinRenderTrigger(renderer), this);
        mannequinOpener = new MannequinOpener(mannequins, access, wardrobeOpener);
        getServer().getPluginManager().registerEvents(new MannequinInteractListener(mannequinMarker, mannequinOpener), this);
        PoseBodies poses = new ScoreboardPoseBodies(getServer());
        wardrobeKinds.addon(WardrobeKind.MANNEQUIN, mannequin -> new PoseButtons(mannequin,
                () -> configuration.settings().mannequins().poses(), poses, configuration::messages));
        MannequinBreaker breaker = new MannequinBreaker(mannequins, mannequinWardrobes, access, renderQueue, poses,
                getServer(), getLogger());
        getServer().getPluginManager().registerEvents(
                new MannequinBreakListener(breaker, mannequinMarker, configuration::messages), this);
    }

    /** Citizens is optional; its classes are only loaded when it is enabled. */
    private void hookCitizens(OutfitRenderer outfits) {
        if (!getServer().getPluginManager().isPluginEnabled(CITIZENS)) {
            return;
        }
        try {
            npcWardrobes = NpcWardrobes.start(this, CitizensHook.skins(),
                    new NpcWardrobes.Shared(configuration, wardrobeKinds, renderRouter, renderQueue, outfits, textureCache,
                            new HttpImageFetcher(BASE_SKIN_TIMEOUT), new BukkitTaskRunner(this)),
                    new WardrobeRepository(storage.wardrobes(WardrobeKind.NPC), storageWriter, getLogger()),
                    new NpcRepository(storage.npcRecords()),
                    new NpcArchive(storage.removedNpcs(), new WardrobeRepository(storage.wardrobes(WardrobeKind.REMOVED_NPC),
                            AsyncWriter.direct(), getLogger()), getLogger()));
            CitizensHook.follow(this, npcWardrobes.lifecycle());
            getLogger().info("Citizens player NPCs can now be dressed.");
        } catch (RuntimeException | LinkageError failed) {
            getLogger().log(Level.WARNING, "Could not hook into Citizens; NPCs can't be dressed.", failed);
        }
    }

    /** SkysongStats is optional; its API classes are only loaded when it is enabled. */
    private void hookSkysongStats() {
        if (!getServer().getPluginManager().isPluginEnabled(SKYSONG_STATS)) {
            return;
        }
        try {
            SkysongStatsHook.register(this, wardrobes, configuration);
            getLogger().info("Worn wardrobe items now count towards SkysongStats.");
        } catch (RuntimeException | LinkageError failed) {
            getLogger().log(Level.WARNING, "Could not hook into SkysongStats; worn items won't count towards stats.", failed);
        }
        try {
            activeCharacters = SkysongStatsHook.activeCharacters();
            if (!SkysongStatsHook.followProfiles(this, skinRenderer::render, baseSkinEditor)) {
                getLogger().warning("This SkysongStats is older than API 1.6.0, so the base skins of deleted profiles"
                        + " are kept.");
            }
            getLogger().info("Base skins now follow each player's SkysongStats profile.");
        } catch (RuntimeException | LinkageError failed) {
            getLogger().log(Level.WARNING, "Could not read SkysongStats profiles; base skins are per player.", failed);
        }
    }

    /**
     * Wires the skin pipeline: wardrobe changes render, the queue signs through MineSkin, the
     * appliers show the result on players and mannequins. Returns the renderer mannequins share.
     */
    private OutfitRenderer startRendering(Supplier<ItemTagGateway> itemTags) {
        BukkitTaskRunner tasks = new BukkitTaskRunner(this);
        TextureCache cache = storage.textures();
        textureCache = cache;
        BaseSkins bases = new BaseSkins(cache, new HttpImageFetcher(BASE_SKIN_TIMEOUT),
                () -> configuration.settings().verbose(), getLogger());
        SkinApplier applier = new SkinApplier(getServer(), tasks, cache);
        mannequinBodies = new PaperMannequinBodies(getServer());
        MannequinSkinApplier mannequinApplier = new MannequinSkinApplier(mannequinBodies, tasks);
        getServer().getPluginManager().registerEvents(mannequinApplier, this);
        ConfiguredSigner signer = new ConfiguredSigner(() -> configuration.settings().mineSkinApiKey(),
                key -> new MineSkinSigner(MineSkinSigner.client(key), DEFAULT_RATE_LIMIT_WAIT,
                        () -> configuration.settings().skinVisibility()));
        renderQueue = RenderQueue.load(getDataFolder().toPath().resolve("render-queue.yml"), signer, cache,
                () -> Duration.ofSeconds(configuration.settings().uploadCooldownSeconds()), Clock.systemUTC(),
                renderRouter = new RenderRouter().route(WearerKind.PLAYER, applier)
                        .route(WearerKind.MANNEQUIN, mannequinApplier),
                new RetryBackoff(() -> configuration.settings().mineSkinRetry()),
                () -> configuration.settings().verbose(), getLogger());
        OutfitRenderer outfits = new OutfitRenderer(itemTags,
                new LayerResolver(galleries, () -> configuration.settings().verbose(), getLogger()),
                cache, renderQueue, () -> configuration.settings().hasMineSkinApiKey());
        baseSkinTextures = new BaseSkinTextures(renderQueue, cache, () -> configuration.settings().hasMineSkinApiKey(),
                tasks, getLogger());
        renderRouter.route(WearerKind.BASE_SKIN, baseSkinTextures);
        getServer().getPluginManager().registerEvents(new BaseSkinSessionListener(baseSkins, baseSkinTextures,
                getLogger()), this);
        CharacterBaseSkins characters = new CharacterBaseSkins(() -> activeCharacters, baseSkins, getLogger());
        SkinRenderer renderer = skinRenderer = new SkinRenderer(wardrobes, configuration, bases, characters,
                new SkinRenderer.Parts(outfits, applier, tasks, getServer(), getLogger()));
        getServer().getPluginManager().registerEvents(new RenderTrigger(renderer, bases, applier), this);
        getServer().getPluginManager().registerEvents(
                new ArmorRenderTrigger(this, configuration::layout, outfits, renderer::render), this);
        getServer().getScheduler().runTaskTimerAsynchronously(this, renderQueue::runNext, QUEUE_PERIOD_TICKS, QUEUE_PERIOD_TICKS);
        return outfits;
    }

    /** After {@code /sw reload}: a new API key may work, so uploads paused for a refused key try again at once. */
    private void resumeRendering() {
        if (renderQueue != null) {
            renderQueue.resume();
        }
    }

    /** Built per upload, so a reload's new size limit and timeout apply at once. */
    private static SkinSource downloader(WardrobeSettings settings, Logger logger) {
        return new SkinDownloader(Duration.ofSeconds(settings.downloadTimeoutSeconds()), settings.maxDownloadKb() * 1024,
                PublicAddressPolicy.system(), logger);
    }

    @Override
    public void onDisable() {
        if (api != null) {
            api.unregister(getServer().getServicesManager());
            api = null;
        }
        // Waiting render jobs are already in render-queue.yml and resume on the next start.
        if (storageWriter != null) {
            // Finishes the queued saves before the database closes.
            storageWriter.close();
            storageWriter = null;
        }
        if (storage != null) {
            storage.close();
            storage = null;
        }
    }

    /** The loaded config.yml and messages.yml. */
    public PluginConfiguration configuration() {
        return configuration;
    }

    /** Where each player's gallery folder is. */
    public GalleryFolders galleryFolders() {
        return galleryFolders;
    }

    /** One loaded wardrobe per player. */
    public WardrobeRepository wardrobes() {
        return wardrobes;
    }

    /** The base skins of every loaded player's characters. */
    public BaseSkinRepository baseSkins() {
        return baseSkins;
    }

    /** The skins waiting for MineSkin. */
    public RenderQueue renderQueue() {
        return renderQueue;
    }

    /** Every placed mannequin. */
    public MannequinRepository mannequins() {
        return mannequins;
    }

    /** What each mannequin wears, keyed by the mannequin's id. */
    public WardrobeRepository mannequinWardrobes() {
        return mannequinWardrobes;
    }

    /** Tells this plugin's mannequin entities apart. */
    public MannequinMarker mannequinMarker() {
        return mannequinMarker;
    }

    /** NPC wardrobes, or empty when Citizens isn't enabled. */
    public Optional<NpcWardrobes> npcWardrobes() {
        return Optional.ofNullable(npcWardrobes);
    }

    /** One loaded gallery per player. */
    public GalleryRepository galleries() {
        return galleries;
    }
}
