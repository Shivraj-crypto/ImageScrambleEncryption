from PIL import Image
import numpy as np
import random
import pickle  # To save/reload indices

def scramble_pixels(image_path, output_path, seed, index_path):
    """
    Scrambles the pixels of an image using a seed for reproducibility.
    """
    # Load the image
    image = Image.open(image_path)
    pixels = np.array(image)

    # Get the dimensions of the image
    height, width, channels = pixels.shape

    # Flatten the pixel array
    flattened_pixels = pixels.reshape(-1, channels)

    # Initialize the random number generator with the seed
    random.seed(seed)

    # Generate shuffled indices
    shuffled_indices = list(range(len(flattened_pixels)))
    random.shuffle(shuffled_indices)

    # Apply scrambling
    scrambled_pixels = flattened_pixels[shuffled_indices]

    # Reshape to original dimensions
    scrambled_image_array = scrambled_pixels.reshape(height, width, channels)

    # Save the scrambled image
    scrambled_image = Image.fromarray(scrambled_image_array)
    scrambled_image.save(output_path)
    print(f"Scrambled image saved to {output_path}")

    # Save the shuffled indices
    with open(index_path, "wb") as f:
        pickle.dump(shuffled_indices, f)
    print(f"Shuffled indices saved to {index_path}")

def unscramble_pixels(scrambled_image_path, output_path, seed, index_path):
    """
    Unscrambles the pixels of an image using the original seed and stored shuffled indices.
    """
    # Load the scrambled image
    scrambled_image = Image.open(scrambled_image_path)
    scrambled_pixels = np.array(scrambled_image)

    # Get the dimensions
    height, width, channels = scrambled_pixels.shape

    # Flatten the pixel array
    flattened_pixels = scrambled_pixels.reshape(-1, channels)

    # Load the shuffled indices
    with open(index_path, "rb") as f:
        shuffled_indices = pickle.load(f)

    # Initialize original pixel array
    original_pixels = np.zeros_like(flattened_pixels)

    # Reconstruct original order
    for original_idx, shuffled_idx in enumerate(shuffled_indices):
        original_pixels[shuffled_idx] = flattened_pixels[original_idx]

    # Reshape to original dimensions
    original_image_array = original_pixels.reshape(height, width, channels)

    # Save the unscrambled image
    original_image = Image.fromarray(original_image_array)
    original_image.save(output_path)
    print(f"Unscrambled image saved to {output_path}")

# Example usage
input_image_path = r"C:\Project\New Idea\pop.jpg"  # Replace with your image path
scrambled_image_path = r"C:\Project\New Idea\scrambled_image.jpg"
unscrambled_image_path = r"C:\Project\New Idea\unscrambled_image.jpg"
index_file_path = r"C:\Project\New Idea\shuffled_indices.pkl"

# Security key (seed)
security_code = 12345

# Scramble
scramble_pixels(input_image_path, scrambled_image_path, security_code, index_file_path)

# Unscramble
unscramble_pixels(scrambled_image_path, unscrambled_image_path, security_code, index_file_path)
