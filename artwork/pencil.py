"""Render the original lacquered tracing pencil with Blender's offline CPU renderer."""

import math
from pathlib import Path
import sys

import bpy
from mathutils import Vector


def material(name, color, roughness, metallic=0.0):
    rgb = tuple(int(color[i:i+2], 16) / 255 for i in (0, 2, 4))
    linear = tuple(((c + 0.055) / 1.055) ** 2.4 if c > 0.04045 else c / 12.92 for c in rgb)
    result = bpy.data.materials.new(name)
    result.use_nodes = True
    shader = result.node_tree.nodes.get("Principled BSDF")
    shader.inputs["Base Color"].default_value = (*linear, 1.0)
    shader.inputs["Roughness"].default_value = roughness
    shader.inputs["Metallic"].default_value = metallic
    return result


def lathe(name, rings, sides, materials, section_material, tip, axis, side, up):
    vertices = []
    for length, radius in rings:
        center = tip + axis * (length / 128.0)
        for i in range(sides):
            theta = 2 * math.pi * i / sides
            vertices.append(center + (side * math.cos(theta) + up * math.sin(theta)) * (radius / 128))
    faces = [tuple(reversed(range(sides)))]
    for ring in range(len(rings) - 1):
        for i in range(sides):
            j = (i + 1) % sides
            faces.append((ring * sides + i, ring * sides + j, (ring + 1) * sides + j, (ring + 1) * sides + i))
    faces.append(tuple(range((len(rings) - 1) * sides, len(rings) * sides)))
    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata(vertices, [], faces)
    mesh.update()
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.collection.objects.link(obj)
    for mat in materials:
        mesh.materials.append(mat)
    for i, face in enumerate(mesh.polygons):
        if 0 < i < len(mesh.polygons) - 1:
            face.material_index = section_material[(i - 1) // sides]
        else:
            face.material_index = section_material[0 if i == 0 else -1]
    bevel = obj.modifiers.new("Machined edge", "BEVEL")
    bevel.width = 0.008
    bevel.segments = 2
    bevel.harden_normals = True


def softbox(name, pos, target, power, width, color):
    lamp = bpy.data.lights.new(name, "AREA")
    lamp.energy = power
    lamp.shape = "DISK"
    lamp.size = width
    lamp.color = color
    obj = bpy.data.objects.new(name, lamp)
    bpy.context.collection.objects.link(obj)
    obj.location = pos
    obj.rotation_euler = (Vector(target) - obj.location).to_track_quat("-Z", "Y").to_euler()


def render(output):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene = bpy.context.scene
    camera = bpy.data.cameras.new("Orthographic")
    camera.type = "ORTHO"
    camera.ortho_scale = 8
    camera_obj = bpy.data.objects.new("Camera", camera)
    bpy.context.collection.objects.link(camera_obj)
    camera_obj.location = (0, 0, 9)
    scene.camera = camera_obj

    tip = Vector(((450 - 512) / 128, (512 - 619) / 128, 0.16))
    axis = Vector((307, 354, 20)).normalized()
    side = Vector((-axis.y, axis.x, 0)).normalized()
    up = axis.cross(side).normalized()
    materials = [
        material("Graphite", "263B39", 0.38, 0.22),
        material("Cut cedar", "D8A46F", 0.60),
        material("Jade lacquer", "08775D", 0.28, 0.15),
        material("Brushed nickel", "CDDBD7", 0.28, 0.78),
        material("Mint end cap", "87BE9D", 0.34, 0.12),
    ]
    lathe("Cedar and graphite", [(0, 0.8), (29, 10), (108, 40.5)], 6, materials, [0, 1], tip, axis, side, up)
    lathe("Hexagonal lacquer", [(107.5, 40.5), (111, 42), (406, 42), (409, 40.8)],
          6, materials, [2, 2, 2], tip, axis, side, up)
    lathe("Ferrule and cap", [(407, 36.1), (409, 37.5), (421, 37.5), (422.5, 36.1), (439, 36.1),
                             (450, 33), (458, 23), (462, 10), (463, 1)],
          36, materials, [3, 3, 3, 4, 4, 4, 4, 4], tip, axis, side, up)
    softbox("Northwest softbox", (-3.8, 3.4, 5), (0, 0, .2), 560, 4.2, (1, .97, .93))
    softbox("Long glass reflection", (3.8, 1.2, 3.2), (0, 0, .2), 235, 3, (.85, .97, 1))
    scene.world = bpy.data.worlds.new("Studio")
    scene.world.use_nodes = True
    scene.world.node_tree.nodes["Background"].inputs[1].default_value = .55
    scene.render.engine = "CYCLES"
    scene.cycles.device = "CPU"
    scene.cycles.samples = 8
    scene.cycles.max_bounces = 2
    scene.cycles.use_denoising = False
    scene.render.threads_mode = "FIXED"
    scene.render.threads = 1
    scene.render.resolution_x = scene.render.resolution_y = 1024
    scene.render.resolution_percentage = 100
    scene.render.film_transparent = True
    scene.render.image_settings.color_mode = "RGBA"
    scene.render.image_settings.file_format = "PNG"
    scene.view_settings.view_transform = "Standard"
    scene.render.filepath = str(output)
    bpy.ops.render.render(write_still=True)


if __name__ == "__main__":
    render(Path(sys.argv[sys.argv.index("--") + 1]))
