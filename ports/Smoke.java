import java.nio.file.*;
import java.util.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

/** Run the actual injected dispatch against a test world without loading Minecraft. */
class Smoke extends ClassLoader {
    Class<?> define(ClassNode node) {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        node.accept(writer);
        byte[] bytes = writer.toByteArray();
        return defineClass(null, bytes, 0, bytes.length);
    }

    ClassNode stub(String name) {
        ClassNode node = new ClassNode();
        node.visit(V16, ACC_PUBLIC, name, null, "java/lang/Object", null);
        MethodVisitor init=node.visitMethod(ACC_PUBLIC,"<init>","()V",null,null);
        init.visitVarInsn(ALOAD,0);
        init.visitMethodInsn(INVOKESPECIAL,"java/lang/Object","<init>","()V",false);
        init.visitInsn(RETURN);
        return node;
    }

    void run(Path folder) throws Exception {
        ClassNode input=new ClassNode();
        new ClassReader(Files.readAllBytes(folder.resolve("RenderHandler.class"))).accept(input,0);
        String clock=Files.readString(folder.resolve("clock"));
        String world=clock.equals("getGameTime")?"net/minecraft/world/level/Level":"net/minecraft/class_1937";
        ClassNode level=stub(world);
        MethodVisitor ticks=level.visitMethod(ACC_PUBLIC,clock,"()J",null,null);
        ticks.visitLdcInsn(108000L);
        ticks.visitInsn(LRETURN);
        Class<?> w=define(level);
        ClassNode toggle=stub(Port.TOGGLE);
        String type="L"+Port.TOGGLE+";";
        toggle.visitField(ACC_PUBLIC|ACC_STATIC,Port.HOURS,type,null,null);
        Class<?> t=define(toggle);
        Object hours=t.getConstructor().newInstance();
        t.getField(Port.HOURS).set(null,hours);

        ClassNode handler=stub(input.name);
        handler.visitField(ACC_PUBLIC,"text","Ljava/lang/String;",null,null);
        MethodVisitor add=handler.visitMethod(ACC_PUBLIC,"addLine","(Ljava/lang/String;)V",null,null);
        add.visitVarInsn(ALOAD,0);
        add.visitVarInsn(ALOAD,1);
        add.visitFieldInsn(PUTFIELD,input.name,"text","Ljava/lang/String;");
        add.visitInsn(RETURN);
        MethodNode test=new MethodNode(ACC_PUBLIC,"render","("+type+"IIL"+world+";)V",null,null);
        handler.methods.add(test);
        int matched=0;
        for (MethodNode m:input.methods) {
            for (AbstractInsnNode n:m.instructions) {
                if (!(n instanceof FieldInsnNode f && f.name.equals(Port.HOURS))) continue;
                matched++;
                LabelNode end=new LabelNode();
                var labels=Map.of(((JumpInsnNode)n.getNext()).label,end);
                for (AbstractInsnNode i=n.getPrevious(); i.getOpcode()!=RETURN; i=i.getNext())
                    test.instructions.add(i.clone(labels));
                test.instructions.add(new InsnNode(RETURN));
                test.instructions.add(end);
                test.instructions.add(new InsnNode(RETURN));
            }
        }
        Port.require(matched==1);
        Class<?> h=define(handler);
        var render=h.getMethod("render",t,int.class,int.class,w);
        Object obj=h.getConstructor().newInstance();
        Object mock=w.getConstructor().newInstance();
        render.invoke(obj,t.getConstructor().newInstance(),0,0,mock);
        Port.require(h.getField("text").get(obj)==null);
        render.invoke(obj,hours,0,0,mock);
        Port.require("Hours: 1.500".equals(h.getField("text").get(obj)));
    }

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.US);
        for (String game:args) new Smoke().run(Path.of("build/classes",game));
    }
}
