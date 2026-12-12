package com.lanezero.car.view;

import com.lanezero.car.CarType;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;

/**
 * PERSON 2. Turns {@link CarGeometry} into a JavaFX 3D node. Person 1 adds the returned {@link Group}
 * to the scene graph and moves/rotates it from {@code Car.getX()/getZ()/getHeading()}; the Garage screen
 * shows the same node on a turntable.
 *
 * <p>JavaFX's Y axis points DOWN, so geometry is mirrored in Y (the car stands on y=0 and rises toward
 * negative Y) and the winding is re-oriented. Forward (+Z) is unchanged. To face the car along its heading
 * apply a Rotate about the Y axis by {@code Math.toDegrees(heading)}.</p>
 */
public final class CarModelFactory {

    private CarModelFactory() {
    }

    public static Group createModel(CarType type) {
        Group model = new Group();
        model.setId("car-model-" + ModelExportTool.modelId(type));
        for (CarGeometry.Part part : CarGeometry.build(type)) {
            MeshView view = new MeshView(toMesh(part));
            view.setId(part.name());
            view.setCullFace(CullFace.BACK);
            Color color = Color.rgb((part.rgb() >> 16) & 0xFF, (part.rgb() >> 8) & 0xFF, part.rgb() & 0xFF);
            PhongMaterial material = new PhongMaterial(color);
            material.setSpecularColor(color.brighter());
            material.setSpecularPower(24);
            view.setMaterial(material);
            model.getChildren().add(view);
        }
        return model;
    }

    static TriangleMesh toMesh(CarGeometry.Part part) {
        float[] src = part.vertices();
        float[] points = new float[src.length];
        for (int i = 0; i < src.length; i += 3) {
            points[i] = src[i];
            points[i + 1] = -src[i + 1];   // JavaFX: +Y is down
            points[i + 2] = src[i + 2];
        }
        int[] tri = part.triangles().clone();
        CarGeometry.orientOutward(points, tri);

        TriangleMesh mesh = new TriangleMesh();
        mesh.getPoints().addAll(points);
        mesh.getTexCoords().addAll(0f, 0f);
        int[] faces = new int[tri.length * 2];
        for (int i = 0; i < tri.length; i++) {
            faces[i * 2] = tri[i];
            faces[i * 2 + 1] = 0;
        }
        mesh.getFaces().addAll(faces);
        return mesh;
    }
}
