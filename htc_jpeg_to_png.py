"""
HTC JPEG+GIF to PNG Converter

Converts HTC's proprietary JPEG format (with embedded GIF alpha mask) to standard PNG.

HTC's Format:
  Standard JPEG with an APP1 (0xFFE1) marker containing:
    - Bytes 0-2: "GIF" signature
    - Bytes 3-6: Total GIF size (little-endian uint32)
    - Bytes 7+:  GIF89a grayscale image data (alpha mask)

  If GIF data exceeds one APP1 segment, continuation segments have:
    - Bytes 0-2: "GIF" signature
    - Bytes 3+:  Continuation of GIF data

  The GIF stores grayscale values where:
    - 0 = fully transparent
    - 255 = fully opaque
    - Values in between = partial transparency

This format was used by HTC and decoded by custom SkJPEGImageDecoder in libskia.so.

Usage:
    python3 htc_jpeg_to_png.py <input_dir> <output_dir>
    python3 htc_jpeg_to_png.py input.jpg output.png

Requirements:
    pip install Pillow
"""

import os
import sys
import glob
import struct
import io
from PIL import Image


def extract_htc_gif_alpha(jpeg_path):
    """
    Extract embedded GIF alpha mask from HTC's custom JPEG format.

    Args:
        jpeg_path: Path to the HTC JPEG file

    Returns:
        PIL Image in 'L' mode (grayscale) for use as alpha channel,
        or None if no embedded GIF found
    """
    with open(jpeg_path, "rb") as f:
        data = f.read()

    if data[:2] != b'\xff\xd8':
        return None

    # Parse JPEG markers to find APP1 segments
    pos = 2
    app1_segments = []

    while pos < len(data) - 1:
        if data[pos] != 0xFF:
            pos += 1
            continue

        marker = data[pos + 1]

        if marker == 0xD9:  # EOI - End of Image
            break
        elif marker == 0xD8:  # SOI - Start of Image
            pos += 2
            continue
        elif marker in (0x00, 0xFF):  # Padding or fill bytes
            pos += 1
            continue
        elif marker == 0xDA:  # SOS - Start of Scan (image data follows)
            break
        else:
            # Marker with length field
            if pos + 3 >= len(data):
                break
            length = (data[pos + 2] << 8) | data[pos + 3]

            if marker == 0xE1:  # APP1 marker
                segment_data = data[pos + 4:pos + 2 + length]
                app1_segments.append(segment_data)

            pos += 2 + length

    # Find APP1 segment with HTC GIF format
    gif_data = None

    for i, segment in enumerate(app1_segments):
        if len(segment) > 7 and segment[:3] == b'GIF':
            # First GIF segment contains size field
            # Bytes 3-6: little-endian total size of complete GIF
            gif_total_size = struct.unpack('<I', segment[3:7])[0]

            # Start collecting GIF data (skip "GIF" + 4-byte size)
            gif_parts = [segment[7:]]
            collected = len(segment) - 7

            # Look for continuation segments in subsequent APP1 markers
            for j in range(i + 1, len(app1_segments)):
                cont_seg = app1_segments[j]
                if len(cont_seg) > 3 and cont_seg[:3] == b'GIF':
                    gif_parts.append(cont_seg[3:])
                    collected += len(cont_seg) - 3

                    if collected >= gif_total_size:
                        break

            gif_data = b''.join(gif_parts)[:gif_total_size]
            break

    if gif_data is None or not gif_data.startswith(b'GIF89a'):
        return None

    try:
        gif = Image.open(io.BytesIO(gif_data))
        return gif.convert('L')  # Convert to grayscale for alpha channel
    except Exception as e:
        print(f"  Warning: Could not parse embedded GIF: {e}", file=sys.stderr)
        return None


def convert_htc_jpeg_to_png(jpeg_path, output_path):
    """
    Convert an HTC JPEG+GIF file to a standard PNG with transparency.

    Args:
        jpeg_path: Path to input HTC JPEG file
        output_path: Path to output PNG file

    Returns:
        Tuple of (success: bool, had_alpha: bool)
    """
    try:
        jpeg = Image.open(jpeg_path).convert("RGB")

        alpha = extract_htc_gif_alpha(jpeg_path)

        if alpha is None:
            jpeg.save(output_path, "PNG", optimize=True)
            return True, False
        else:
            if alpha.size != jpeg.size:
                alpha = alpha.resize(jpeg.size, Image.LANCZOS)

            rgba = jpeg.copy()
            rgba.putalpha(alpha)
            rgba.save(output_path, "PNG", optimize=True)
            return True, True

    except Exception as e:
        print(f"  Error converting {jpeg_path}: {e}", file=sys.stderr)
        return False, False


def convert_directory(input_dir, output_dir):
    """
    Convert all JPEG files in a directory tree.

    Args:
        input_dir: Source directory containing HTC JPEGs
        output_dir: Destination directory for PNGs
    """
    jpg_files = sorted(glob.glob(os.path.join(input_dir, "**/*.jpg"), recursive=True))

    if not jpg_files:
        print(f"No JPEG files found in {input_dir}")
        return

    print(f"Converting {len(jpg_files)} JPEG files...\n")

    converted = 0
    with_alpha = 0
    errors = 0

    for jpg_path in jpg_files:
        rel_path = os.path.relpath(jpg_path, input_dir)
        out_path = os.path.join(output_dir, rel_path.replace('.jpg', '.png'))

        os.makedirs(os.path.dirname(out_path), exist_ok=True)

        success, had_alpha = convert_htc_jpeg_to_png(jpg_path, out_path)

        name = os.path.basename(jpg_path)
        if success:
            status = "✓ alpha" if had_alpha else "  RGB  "
            print(f"{status}  {name:30s} → {os.path.basename(out_path)}")
            converted += 1
            if had_alpha:
                with_alpha += 1
        else:
            print(f"✗ ERROR  {name}")
            errors += 1

    print(f"\n{'='*60}")
    print(f"Converted: {converted} files")
    print(f"  With alpha: {with_alpha}")
    print(f"  RGB only: {converted - with_alpha}")
    if errors:
        print(f"  Errors: {errors}")
    print(f"\nOutput: {os.path.abspath(output_dir)}/")


def main():
    if len(sys.argv) < 2:
        print(__doc__)
        print("usage:")
        print("  python3 htc_jpeg_to_png.py Teeter_debug_build/res converted_pngs")
        print("  python3 htc_jpeg_to_png.py ball.jpg ball.png")
        sys.exit(1)

    input_path = sys.argv[1]

    if os.path.isdir(input_path):
        output_dir = sys.argv[2] if len(sys.argv) > 2 else "converted_pngs"
        convert_directory(input_path, output_dir)
    elif os.path.isfile(input_path):
        if len(sys.argv) > 2:
            output_path = sys.argv[2]
        else:
            output_path = input_path.replace('.jpg', '.png')

        os.makedirs(os.path.dirname(output_path) or '.', exist_ok=True)
        success, had_alpha = convert_htc_jpeg_to_png(input_path, output_path)

        if success:
            alpha_str = "with alpha" if had_alpha else "RGB only"
            print(f"Converted: {output_path} ({alpha_str})")
        else:
            print(f"Failed to convert {input_path}")
            sys.exit(1)
    else:
        print(f"Error: {input_path} not found")
        sys.exit(1)


if __name__ == "__main__":
    main()
