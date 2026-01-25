# Image Scramble Encryption

## Overview

This project demonstrates a simple image "encryption" concept by scrambling pixel positions using a deterministic random seed. Given the same seed (security code) and the saved shuffle indices, the image can be reconstructed.

> Note: This is **not** cryptographic encryption. It is a pixel permutation technique intended for learning and experimentation.

## How It Works

- Load the image into a NumPy array.
- Flatten pixels into a 1D list.
- Shuffle pixel indices with a seeded RNG.
- Save the scrambled image and the shuffled index list.
- Unscramble by reversing the permutation using the stored indices.

## Project Structure

```
ImageScrambleEncryption/
├── ImageConfi (alpah 1.1).py
├── ImageConfi (alpah 1.1).txt
├── pop.jpg
├── scrambled_image.jpg
├── shuffled_indices.pkl
├── unscrambled_image.jpg
├── Test1/
├── Test2/
└── Test3/
```

## Requirements

- Python 3.x
- Pillow
- NumPy

Install dependencies:

```bash
pip install pillow numpy
```

## Usage

1. Open `ImageConfi (alpah 1.1).py` and update the file paths:

```python
input_image_path = r"C:\Path\To\pop.jpg"
scrambled_image_path = r"C:\Path\To\scrambled_image.jpg"
unscrambled_image_path = r"C:\Path\To\unscrambled_image.jpg"
index_file_path = r"C:\Path\To\shuffled_indices.pkl"
```

2. Set a security code (seed):

```python
security_code = 12345
```

3. Run the script:

```bash
python "ImageConfi (alpah 1.1).py"
```

The script will generate:

- `scrambled_image.jpg`
- `shuffled_indices.pkl`
- `unscrambled_image.jpg`

## Notes and Limitations

- You must keep `shuffled_indices.pkl` and the same `security_code` to restore the image.
- This method only permutes pixels; it does **not** change pixel values.
- Large images will produce large index files.
- The example uses absolute Windows paths; change them to your local paths.

## Disclaimer

This project is intended for educational purposes only.
