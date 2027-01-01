# Groove Guru teacher motion samples

- thumka_teacher.mp4: 2-second sample. The India teacher photo (app/src/main/assets/teachers/in.jpg) follows our own drawn Thumka motion (tools/thumka_driving.mp4).
  Made free, anonymously, with the Hugging Face Space alexnasa/Wan2.2-Animate-ZEROGPU (Wan 2.2 Animate, Apache 2.0), mode "Pose Retarget", "Low Res", about 37 s on their GPU. No watermark.
  Low Res blurs the face. Medium/High Res need more free GPU time than an anonymous user gets per day.

## With a free Hugging Face account (1 Jan 2027)

- `thumka_teacher_med.mp4`: same Space and inputs as above, Pose Retarget, **Medium Res**, 2 s. Took 44 s of free GPU time.
- `thumka_1.png` (standing, arms relaxed), `thumka_2.png` (hands together at the chest, closer to a namaste than a clap), `thumka_3.png` (thumka: arm up, hand on waist).
  - Made from `thumka.jpg` with the Space prithivMLmods/Qwen-Image-Edit-2511-LoRAs-Fast, LoRA "Ultra-Realistic-Portrait", 4 steps, seed 7. About 8-24 s each, no watermark.
  - They turn the drawn teacher into a photo-real woman, with the same outfit and pose family.
  - The official Qwen/Qwen-Image-Edit-2511 Space still refuses the job: it asks for 360 s of GPU, more than the free account may use.

- `thumka_real_moving.mp4`: the photo-real `thumka_1.png` animated with `thumka_driving.mp4`, Pose Retarget, Low Res, 1 s (31 s of GPU time). The moves are right but the picture is blurry. After this, the free daily quota was used up; it resets about 09:20 UTC on 2 Jan.
