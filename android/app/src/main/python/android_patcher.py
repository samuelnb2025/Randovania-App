import json

from mars_patcher.patcher import patch


def patch_rom(rom_path: str, output_path: str, patch_data_path: str) -> None:
    with open(patch_data_path, encoding="utf-8") as patch_file:
        patch_data = json.load(patch_file)

    patch(rom_path, output_path, patch_data, lambda _message, _progress: None)
