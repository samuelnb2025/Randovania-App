import asyncio
import json
from importlib import resources
from pathlib import Path
from shutil import copyfileobj
from threading import Lock

_data_root = None
_data_lock = Lock()
_progress_message = "Preparando o gerador…"


def _copy_resource(source, destination):
    if source.is_dir():
        destination.mkdir(parents=True, exist_ok=True)
        for child in source.iterdir():
            _copy_resource(child, destination / child.name)
    else:
        destination.parent.mkdir(parents=True, exist_ok=True)
        with source.open("rb") as source_file, destination.open("wb") as destination_file:
            copyfileobj(source_file, destination_file)


def _prepare_data(data_root):
    global _data_root
    root = Path(data_root)

    with _data_lock:
        if _data_root == root and (root / ".ready").is_file():
            return

        package = resources.files("randovania")
        games = package.joinpath("games")
        for game in games.iterdir():
            presets = game.joinpath("presets")
            if presets.is_dir():
                for preset in presets.iterdir():
                    if preset.name.endswith(".rdvpreset"):
                        _copy_resource(preset, root / "games" / game.name / "presets" / preset.name)

        fusion = games.joinpath("fusion")
        for directory in ("logic_database", "pickup_database"):
            _copy_resource(fusion.joinpath(directory), root / "games" / "fusion" / directory)
        _copy_resource(
            fusion.joinpath("assets").joinpath("migration_data.json"),
            root / "games" / "fusion" / "assets" / "migration_data.json",
        )

        root.mkdir(parents=True, exist_ok=True)
        (root / ".ready").touch()

        import randovania

        randovania.get_file_path = lambda: root
        _data_root = root


def list_fusion_presets(data_root):
    _prepare_data(data_root)
    from randovania.game.game_enum import RandovaniaGame
    from randovania.layout.versioned_preset import VersionedPreset

    game = RandovaniaGame.FUSION
    presets = []
    for filename in game.data.presets:
        path = game.data_path.joinpath("presets", filename)
        preset = VersionedPreset.from_file_sync(path).get_preset()
        presets.append({"filename": filename, "name": preset.name})

    return json.dumps(presets)


def get_progress():
    return _progress_message


def generate_fusion_seed(data_root, preset_filename, seed_number, output_path):
    global _progress_message
    _prepare_data(data_root)
    _progress_message = "Carregando preset…"

    from randovania.game.game_enum import RandovaniaGame
    from randovania.games.fusion.layout.fusion_cosmetic_patches import FusionCosmeticPatches
    from randovania.generator.generator import generate_and_validate_description
    from randovania.interface_common.worlds_configuration import WorldsConfiguration
    from randovania.layout.generator_parameters import GeneratorParameters
    from randovania.layout.versioned_preset import VersionedPreset

    game = RandovaniaGame.FUSION
    if preset_filename not in game.data.presets:
        raise ValueError("O preset selecionado não é compatível com Metroid Fusion.")

    seed_number = int(seed_number)
    preset_path = game.data_path.joinpath("presets", preset_filename)
    preset = VersionedPreset.from_file_sync(preset_path).get_preset()
    parameters = GeneratorParameters(seed_number=seed_number, spoiler=False, presets=[preset])

    def update_progress(message):
        global _progress_message
        _progress_message = str(message)

    _progress_message = "Gerando e validando a seed…"
    description = asyncio.run(
        generate_and_validate_description(
            parameters,
            status_update=update_progress,
            resolve_after_generation=True,
            resolver_timeout=180,
        )
    )

    _progress_message = "Preparando os dados do patch…"
    factory = preset.game.patch_data_factory(
        description,
        WorldsConfiguration(world_index=0, world_names={0: "Jogador"}),
        FusionCosmeticPatches.default(),
    )
    patch_data = factory.create_data()
    patch_data.pop("_randovania_meta", None)

    output = Path(output_path)
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps(patch_data, separators=(",", ":")), encoding="utf-8")

    _progress_message = "Seed gerada e validada."
    return json.dumps(
        {
            "seed_number": seed_number,
            "seed_hash": description.shareable_hash,
            "word_hash": description.shareable_word_hash,
            "preset_name": preset.name,
            "patch_path": str(output),
        }
    )
