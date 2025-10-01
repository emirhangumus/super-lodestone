# SuperLodestone Plugin v2.0.0

An advanced teleportation plugin for Minecraft 1.21+ (Purpur) servers that enhances the vanilla lodestone functionality.

## Features

### 🔨 New Crafting Recipe
Super Lodestones are crafted using premium materials:
```
[Blaze Rod] [Ender Eye] [Blaze Rod]
[Diamond Block] [Lodestone] [Diamond Block]  
[Netherite Ingot] [Ender Pearl] [Netherite Ingot]
```

### 🔒 Access Control System
- **Private Mode**: Only the owner and players they allow can bind to the lodestone
- **Public Mode**: Anyone can bind to and use the lodestone
- Owners can toggle between public/private modes using `/sl manage`

### 👥 Ownership Tracking
- Each Super Lodestone tracks who placed it
- Players can see ownership information when right-clicking a lodestone
- Only owners (or admins) can break their own Super Lodestones

### 📍 Binding Limits
- Players can bind to a maximum of 8 Super Lodestones (configurable)
- Prevents spam and maintains server performance
- Admins bypass this limit

### 🗑️ Auto-Cleanup
- When a Super Lodestone is broken, it's automatically removed from all players' bind lists
- Prevents broken teleport destinations
- Maintains data integrity

## Commands

### Player Commands
- `/sl` - Show help menu
- `/sl list` - List your bound lodestones with owner info
- `/sl tp <name|#|id>` - Teleport to a bound lodestone
- `/sl unbind <name|#|id>` - Remove a lodestone from your bind list
- `/sl name <name|#|id> <new name>` - Rename a bound lodestone
- `/sl manage` - Manage your owned lodestones (change public/private)

### Admin Commands
- `/sl admin` - Show admin help
- `/sl admin reload` - Reload configuration
- `/sl admin stats` - View plugin statistics

## Permissions

- `superlodestone.use` - Basic usage (default: true)
- `superlodestone.admin` - Administrative access (default: op)

## Configuration (config.yml)

```yaml
messages:
  prefix: "&6[SuperLodestone]&r "

# Maximum number of lodestones a player can bind to
max-binds: 8

# Default access mode for new Super Lodestones (public/private)  
default-access-mode: "private"
```

## Usage Guide

### 1. Crafting a Super Lodestone
Gather the required materials and craft using the recipe above. The resulting Super Lodestone will have special properties.

### 2. Placing and Configuring
- Place the Super Lodestone where you want a teleport point
- Right-click to view information about the lodestone
- Use `/sl manage` to change between public/private access

### 3. Binding to Lodestones
- **Sneak + Right-click** on any Super Lodestone to bind to it
- Public lodestones can be bound by anyone
- Private lodestones can only be bound by the owner
- You can bind to up to 8 lodestones

### 4. Teleporting
- Use `/sl list` to see your bound lodestones
- Use `/sl tp <number>` or `/sl tp <name>` to teleport
- Example: `/sl tp 1` or `/sl tp home`

### 5. Managing Your Lodestones
- Use `/sl manage` to see lodestones you own
- Use `/sl manage <#> public` to make a lodestone public
- Use `/sl manage <#> private` to make it private

## Technical Details

### Data Storage
- Uses YAML files for persistent storage
- Tracks lodestone locations, owners, access modes
- Maintains player bind lists and custom names

### Performance
- Efficient lookup systems for large numbers of lodestones
- Automatic cleanup prevents data bloat
- Configurable limits prevent abuse

### Compatibility
- Designed for Minecraft 1.21+ 
- Compatible with Purpur server software
- Works with other plugins (no conflicts expected)

## Changes from v1.0.0

1. **New Crafting Recipe**: Much more expensive and balanced
2. **Ownership System**: Track who owns each lodestone
3. **Access Control**: Public/private modes for lodestones
4. **Binding Limits**: Configurable maximum binds per player
5. **Enhanced UI**: Better information display and management
6. **Auto-Cleanup**: Automatic removal from bind lists when broken
7. **Admin Tools**: Statistics and management commands

## Installation

1. Download the `SuperLodestone-2.0.0.jar` from the `build/libs/` folder
2. Place it in your server's `plugins/` directory
3. Restart the server
4. Configure settings in `plugins/SuperLodestone/config.yml` if needed

## Support

For issues, suggestions, or questions about the SuperLodestone plugin, please check:
- Server console for error messages
- Plugin data files in `plugins/SuperLodestone/`
- Configuration settings in `config.yml`