import java.nio.file.*;
import java.util.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.*;
import static org.objectweb.asm.Opcodes.*;

/** Apply the source changes to each remapped release without rebuilding Loom's dependencies. */
public class Port {
    static final String ROOT = "fi/dy/masa/minihud/";
    static final String TOGGLE = ROOT + "config/InfoToggle";
    static final String HOURS = "TIME_HOURS";
    static final String WORLD = "TIME_WORLD";

    static void require(boolean ok) {
        if (!ok) throw new IllegalStateException("Unsupported MiniHUD layout");
    }

    static MethodNode method(ClassNode c, String name) {
        return c.methods.stream().filter(m -> m.name.equals(name)).findFirst().orElseThrow();
    }

    // Append instead of inserting, preserving upstream ordinals and saved line positions.
    static void toggle(ClassNode c) {
        int count = (int)c.fields.stream().filter(f -> (f.access & ACC_ENUM) != 0).count();
        String desc = "L" + TOGGLE + ";";
        c.fields.add(new FieldNode(ACC_PUBLIC|ACC_STATIC|ACC_FINAL|ACC_ENUM, HOURS, desc, null, null));
        InsnList init = method(c, "<clinit>").instructions;
        InsnList extra = new InsnList();
        AbstractInsnNode last = null;
        for (AbstractInsnNode n : init) {
            if (n instanceof FieldInsnNode f && f.getOpcode()==PUTSTATIC && f.desc.equals(desc)) {
                last = n;
                if (!WORLD.equals(f.name)) continue;
                AbstractInsnNode start = n;
                while (start.getOpcode()!=NEW) start=start.getPrevious();
                boolean ordinal = false;
                for (AbstractInsnNode i=start; i!=n; i=i.getNext()) {
                    if (ordinal) {
                        extra.add(new LdcInsnNode(count));
                        ordinal=false;
                    } else if (i instanceof LdcInsnNode l && WORLD.equals(l.cst)) {
                        extra.add(new LdcInsnNode(HOURS));
                        ordinal=true;
                    } else if (i instanceof LdcInsnNode l && "infoTimeWorld".equals(l.cst)) {
                        extra.add(new LdcInsnNode("infoTimeHours"));
                    } else if (i instanceof LdcInsnNode l && l.cst.toString().startsWith("Show the current world time")) {
                        extra.add(new LdcInsnNode("World age in hours at 20 ticks per second"));
                    } else if (i.getOpcode()==ICONST_2) {
                        extra.add(new LdcInsnNode(count));
                    } else if (i.getOpcode()>=0) extra.add(i.clone(null));
                }
                extra.add(new FieldInsnNode(PUTSTATIC, TOGGLE, HOURS, desc));
            }
        }
        require(extra.size()>=9);
        init.insert(last, extra);
        InsnList values = method(c,"$values").instructions;
        AbstractInsnNode array = values.getFirst();
        while (array.getOpcode()!=ANEWARRAY) array=array.getNext();
        values.set(array.getPrevious(),new LdcInsnNode(count+1));
        InsnList append = new InsnList();
        append.add(new InsnNode(DUP));
        append.add(new LdcInsnNode(count));
        append.add(new FieldInsnNode(GETSTATIC,TOGGLE,HOURS,desc));
        append.add(new InsnNode(AASTORE));
        AbstractInsnNode end=values.getLast();
        while (end.getOpcode()!=ARETURN) end=end.getPrevious();
        values.insertBefore(end,append);
    }

    static void render(ClassNode c, String clock) {
        String level = clock.equals("getGameTime") ? "net/minecraft/world/level/Level" : "net/minecraft/class_1937";
        int edits=0;
        for (MethodNode m:c.methods) {
            if (!m.desc.equals("(L"+TOGGLE+";)V")) continue;
            for (AbstractInsnNode n:m.instructions.toArray()) {
                if (!(n instanceof FieldInsnNode f && WORLD.equals(f.name) && TOGGLE.equals(f.owner))) continue;
                AbstractInsnNode load=n.getPrevious();
                require(load instanceof VarInsnNode v && v.var==1 && v.getOpcode()==ALOAD);
                AbstractInsnNode frame=load.getPrevious();
                while (frame.getOpcode()<0 && !(frame instanceof FrameNode)) frame=frame.getPrevious();
                require(frame instanceof FrameNode);
                FrameNode state=(FrameNode)frame;
                require(state.local.get(4).equals(level) && state.stack.isEmpty());
                InsnList code=new InsnList();
                LabelNode next=new LabelNode();
                code.add(load.clone(null));
                code.add(new FieldInsnNode(GETSTATIC,TOGGLE,HOURS,f.desc));
                code.add(new JumpInsnNode(IF_ACMPNE,next));
                code.add(new VarInsnNode(ALOAD,0));
                code.add(new VarInsnNode(ALOAD,4));
                code.add(new MethodInsnNode(INVOKEVIRTUAL,level,clock,"()J"));
                code.add(new MethodInsnNode(INVOKESTATIC,ROOT+"Hours","format","(J)Ljava/lang/String;"));
                code.add(new MethodInsnNode(INVOKEVIRTUAL,c.name,"addLine","(Ljava/lang/String;)V"));
                code.add(new InsnNode(RETURN));
                code.add(next);
                code.add(state.clone(new HashMap<>()));
                m.instructions.insertBefore(load,code);
                edits++;
            }
        }
        require(edits==1);
    }

    public static void main(String[] args) throws Exception {
        for (String arg:args) {
            Path path=Path.of(arg);
            ClassNode c=new ClassNode();
            new ClassReader(Files.readAllBytes(path)).accept(c,ClassReader.EXPAND_FRAMES);
            if (c.name.equals(TOGGLE)) toggle(c);
            else if (c.name.endsWith("/RenderHandler")) render(c,Files.readString(path.resolveSibling("clock")));
            else {
                int edits=0, modes=0;
                for (AbstractInsnNode n:method(c,"<clinit>").instructions) {
                    // MaLiLib REGULAR ignores the custom date pattern.
                    if (n instanceof FieldInsnNode f && f.owner.endsWith("/time/TimeFormat")
                            && f.name.equals("REGULAR")) {
                        f.name="FORMATTED";
                        modes++;
                    }
                    if (n instanceof LdcInsnNode l && "yyyy-MM-dd HH:mm:ss".equals(l.cst)) {
                        l.cst="dd.MM.yyyy HH:mm:ss";
                        edits++;
                    }
                }
                require(edits==1);
                require(modes==c.fields.stream().filter(f->f.name.equals("DATE_FORMAT_TYPE")).count());
            }
            ClassWriter out=new ClassWriter(ClassWriter.COMPUTE_MAXS);
            c.accept(out);
            byte[] result=out.toByteArray();
            ClassNode check=new ClassNode();
            new ClassReader(result).accept(check,0);
            for (MethodNode m:check.methods) new Analyzer<>(new BasicVerifier()).analyze(check.name,m);
            Files.write(path,result);
        }
    }
}
