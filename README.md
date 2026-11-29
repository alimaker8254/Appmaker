# Telegram Echo Bot

A minimal Telegram bot that copies each incoming message back to the same chat.

## Setup

1. Open **Settings → Secrets and variables → Actions** in this repository.
2. Select **New repository secret**.
3. Set the name to `BOT_TOKEN` and paste the token from BotFather as the secret value.
4. Open the **Actions** tab, choose **Telegram Echo Bot**, and select **Run workflow**.

The workflow also starts on a schedule. GitHub-hosted Actions are not a guaranteed 24/7 hosting service; scheduled runs can be delayed, and each run is limited to 350 minutes.
