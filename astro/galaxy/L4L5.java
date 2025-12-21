package astro.galaxy;

import java.awt.*;
import java.awt.event.*;
// import java.awt.image.*;
// import java.util.*;
// import java.io.*;
import java.net.URI;
// import java.text.*;
import javax.swing.*;

import myutil.*;

public class L4L5 extends JPanel implements SimApp, ActionListener, WindowListener,
						ItemListener
{	
	JTextField DT;
	JTextField J0;
	JTextField WARP;
	JTextField N;
	JTextField M0;
	JTextField M1;
	JTextField M2;
	JTextField ECC;

	JButton START;
	JButton PAUSEPLAY;
	JButton TRAIL;
	JButton ZOOMIN;
	JButton ZOOMOUT;
	JButton SHOWORIG;

	// Menu item reference for syncing with button
	CheckboxMenuItem menuTrailsItem;

	JPanel cp;
	JPanel tp;
	JPanel bp;
	L4L5Canvas cc;

	double dt;
	int j0;
	int warp, n;
	int integrator;
	double zoom = 8;
	boolean showorig = false;
	boolean randwalk = true;
	final int MIDPOINT=2;

        public static void main(String[] args) {
                // Enable macOS screen menu bar
                System.setProperty("apple.laf.useScreenMenuBar", "true");
                System.setProperty("apple.awt.application.name", "L4L5 Simulator");

                L4L5 l4l5 = new L4L5();
                AppletFrame frame = new AppletFrame(l4l5, 1000, 1000);

                // Create macOS menu bar
                l4l5.setupMenuBar(frame);
        }

	public void init()
	{	
	    int j;

	    setFont(new Font("Courier", Font.BOLD, 12));
	    setBackground(Color.white);

	    DT = new JTextField(6);
	    J0 = new JTextField(6);
	    WARP = new JTextField(6);
	    N = new JTextField(6);
	    M0 = new JTextField(6);
	    M1 = new JTextField(6);
	    M2 = new JTextField(6);
	    ECC = new JTextField(6);
	    DT.setText("1.0e-4");
	    J0.setText("-1");
	    WARP.setText("500");
	    N.setText("7");
	    M0.setText("333000"); // Sun
	    M1.setText("318");    // Jupiter
	    M2.setText("95.2");   // Saturn
	    ECC.setText("0.0");

	    START   = new JButton("Start");
	    PAUSEPLAY = new JButton("Pause");
	    TRAIL = new JButton("Show Trails");
	    ZOOMIN = new JButton("+");
	    ZOOMOUT = new JButton("-");
	    SHOWORIG = new JButton("Orig");

	    START.addActionListener( this );
	    PAUSEPLAY.addActionListener( this );
	    TRAIL.addActionListener( this );
	    DT.addActionListener( this );
	    J0.addActionListener( this );
	    WARP.addActionListener( this );
	    N.addActionListener( this );
	    M0.addActionListener( this );
	    M1.addActionListener( this );
	    M2.addActionListener( this );
	    ECC.addActionListener( this );
	    ZOOMIN.addActionListener( this );
	    ZOOMOUT.addActionListener( this );
	    SHOWORIG.addActionListener( this );

	    START.setToolTipText("Start the simulation");
	    PAUSEPLAY.setToolTipText("Pause the simulation");
	    TRAIL.setToolTipText("Show historical trails");
	    ZOOMIN.setToolTipText("Zoom in");
	    ZOOMOUT.setToolTipText("Zoom out");
	    SHOWORIG.setToolTipText("Show original trajectories");

	    cp = new JPanel();
	    cp.setLayout(new BoxLayout(cp, BoxLayout.X_AXIS));
	    cp.add(new JLabel("m0="));
	    cp.add(M0);
	    cp.add(Box.createRigidArea(new Dimension(5,5)));
	    cp.add(new JLabel("m1="));
	    cp.add(M1);
	    cp.add(Box.createRigidArea(new Dimension(5,5)));
	    cp.add(new JLabel("m2="));
	    cp.add(M2);
	    cp.add(Box.createRigidArea(new Dimension(5,5)));
	    cp.add(new JLabel("ecc="));
	    cp.add(ECC);
	    cp.add(Box.createRigidArea(new Dimension(5,5)));

	    tp = new JPanel();
	    tp.setLayout(new BoxLayout(tp, BoxLayout.X_AXIS));
	    tp.add(Box.createRigidArea(new Dimension(5,5)));
	    tp.add(new JLabel("dt="));
	    tp.add(DT);
	    tp.add(Box.createRigidArea(new Dimension(5,5)));
	    tp.add(new JLabel("warp="));
	    tp.add(WARP);
	    tp.add(Box.createRigidArea(new Dimension(5,5)));
	    tp.add(new JLabel("center on="));
	    tp.add(J0);

	    bp = new JPanel();
	    bp.setLayout(new BoxLayout(bp, BoxLayout.X_AXIS));
	    bp.add(START);
	    bp.add(PAUSEPLAY);
	    bp.add(TRAIL);
	    bp.add(ZOOMIN);
	    bp.add(ZOOMOUT);
	    bp.add(SHOWORIG);

	    cc = new L4L5Canvas();
	    cc.setSize(500,500);
	    cc.setVisible(true);

	    Container c = this;
	    c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
	    c.add(cc);
	    c.add(cp);
	    c.add(tp);
	    c.add(bp);
	}

	public void start() {
		// No-op for this simulation
	}

	public void itemStateChanged(ItemEvent e) {
	  zoom = 8;
	  DT.setText(""+dt); WARP.setText(""+warp); N.setText(""+n);
	  J0.setText(""+j0);
	}

        public void actionPerformed(ActionEvent e)
        {
	    int j;
	    double mv;
	    double r=0, th=0, v=0;
	    double G, r0;

	    G=1.177e-4;
	    r0 = 0.0;

	    n = SL.atoi(N.getText());
	    int n7 = (n<7)?7:n;

	    double m[];
	    double x[];
	    double y[];
	    double z[];
	    double vx[];
	    double vy[];
	    double vz[];
	    double rad[];
	    Color  col[];
	    double pathx[][] = null;
	    double pathy[][] = null;
	    double pathz[][] = null;
	    double[][] as = null;
	    double[][] ac = null;
	    double[][] bs = null;
	    double[][] bc = null;
	    int i, k, M=0, N=0, K=0;

	    integrator = MIDPOINT;

	    if (e.getSource() == START) {
		n = 3;
		G=1.177e-4;
		M=100;
		N=0;
		K=0;
		pathx = null; pathy = null; pathz = null;
		pathx = new double[n][M];
		pathy = new double[n][M];
		pathz = new double[n][M];
		m = new double[n];
		x = new double[n];
		y = new double[n];
		z = new double[n];
		vx = new double[n];
		vy = new double[n];
		vz = new double[n];
		rad = new double[n];
		col = new Color[n];
		double ecc;
		m[0] = SL.atof(M0.getText());
		m[1] = SL.atof(M1.getText());
		m[2] = SL.atof(M2.getText());
		System.out.println("Stable if "
			+(32*m[2]*(m[0]+m[1])
			 +27*(m[0]-m[1])*(m[0]-m[1])
			 -23*(m[0]+m[1])*(m[0]+m[1]))+" >= 0 \n");
		ecc = SL.atof(ECC.getText());
		rad[0] = 100*0.0046; rad[1] = 100*0.0004758; rad[2] = 100*0.0004027;
		col[0] = new Color( (float) 1.0, (float) 1.0, (float) 0.0);
		col[1] = new Color( (float) 0.3, (float) 1.0, (float) 1.0);
		col[2] = new Color( (float) 0.3, (float) 1.0, (float) 1.0);
		double p;
		double c;
		double Mass = m[0]+m[1]+m[2];

		r0 = 1;
		x[0] =  0; y[0] = 0; z[0] = 0;
		x[1] = r0; y[1] = 0; z[1] = 0;
		x[2] = r0/2; y[2] = r0*Math.sqrt(3)/2; z[2] = 0;
		double xc = (m[0]*x[0]+m[1]*x[1]+m[2]*x[2])/Mass;
		double yc = (m[0]*y[0]+m[1]*y[1]+m[2]*y[2])/Mass;
		x[0] -= xc; y[0] -= yc;
		x[1] -= xc; y[1] -= yc;
		x[2] -= xc; y[2] -= yc;
		for (i=0; i<3; i++) {
		    th = Math.atan2(y[i],x[i]);
		    r = Math.sqrt(x[i]*x[i]+y[i]*y[i]+z[i]*z[i]);
		    p = r*(1+ecc);
		    c = G*Mass*Math.pow(r/r0,3);
		    v = Math.sqrt(p*c)/r;
		    vx[i] = -v*Math.sin(th);
		    vy[i] =  v*Math.cos(th);
		    vz[i] = 0;
		    for (k=0; k<M; k++) {
			double t = (2*Math.PI*k)/M;
			pathx[i][k] = Math.cos(t)*p/(1 + ecc*Math.cos(t-th));
			pathy[i][k] = Math.sin(t)*p/(1 + ecc*Math.cos(t-th));
			pathz[i][k] = 0;
		    }
		}

		dt = SL.atof(DT.getText());
		j0 = SL.atoi(J0.getText());
		warp = SL.atoi(WARP.getText());

		r0 = (rad[0]+rad[1]+rad[2])/300;
		cc.setParams( n,m,x,y,z,vx,vy,vz,rad,col,pathx,pathy,pathz,
			      G,r0,dt,j0,warp,zoom,integrator,showorig,
			      randwalk);
		cc.timer.start();
	    } else if (e.getSource() == PAUSEPLAY) {
		if (PAUSEPLAY.getText().equals("Pause")) {
		    PAUSEPLAY.setText("Play");
		    PAUSEPLAY.setToolTipText("Restart the simulation");
		    cc.timer.stop();
		} else
		if (PAUSEPLAY.getText().equals("Play")) {
		    PAUSEPLAY.setText("Pause");
		    PAUSEPLAY.setToolTipText("Pause the simulation");
		    cc.timer.start();
		} 
	    } else if (e.getSource() == TRAIL) {
		if (TRAIL.getText().equals("Show Trails")) {
		    TRAIL.setText("Hide Trails");
		    TRAIL.setToolTipText("Show historical trails");
		    cc.setTrails(true);
		    if (menuTrailsItem != null) menuTrailsItem.setState(true);
		} else
		if (TRAIL.getText().equals("Hide Trails")) {
		    TRAIL.setText("Show Trails");
		    TRAIL.setToolTipText("Hide historical trails");
		    cc.setTrails(false);
		    if (menuTrailsItem != null) menuTrailsItem.setState(false);
		} 
	    } else if (e.getSource() == SHOWORIG) {
		if (SHOWORIG.getText().equals("Orig")) {
		    SHOWORIG.setText("Current");
		    SHOWORIG.setToolTipText("Show current position");
		    showorig = true;
		} else
		if (SHOWORIG.getText().equals("Current")) {
		    SHOWORIG.setText("Orig");
		    SHOWORIG.setToolTipText("Show original position");
		    showorig = false;
		} 
		cc.setAnimEffects(dt,j0,warp,zoom,showorig);
	    } else if (e.getSource() == ZOOMIN) {
		zoom /= 2;
		if (cc != null) {
		    cc.setAnimEffects(dt,j0,warp,zoom,showorig);
		    cc.timer.start();
		}
	    } else if (e.getSource() == ZOOMOUT) {
		zoom *= 2;
		if (cc != null) {
		    cc.setAnimEffects(dt,j0,warp,zoom,showorig);
		    cc.timer.start();
		}
	    } else if (e.getSource() == DT) {
		dt = SL.atof(DT.getText());
		if (cc != null) {
		    cc.setAnimEffects(dt,j0,warp,zoom,showorig);
		    cc.timer.start();
		}
	    } else if (e.getSource() == J0) {
		j0 = SL.atoi(J0.getText());
		if (j0 >= n) {j0 = n; J0.setText(""+j0);}
		if (j0 <  0) {j0 = 0; J0.setText(""+j0);}
		if (cc != null) {
		    cc.setAnimEffects(dt,j0,warp,zoom,showorig);
		    cc.timer.start();
		}
	    } else if (e.getSource() == WARP) {
		warp = SL.atoi(WARP.getText());
		if (cc != null) {
		    cc.setAnimEffects(dt,j0,warp,zoom,showorig);
		    cc.timer.start();
		}
	    }
        }

	public void stop()
	{
	    if (cc != null) if (cc.timer != null) cc.timer.stop();
	}

	public void windowClosing(WindowEvent e)
	{
	    cc.timer.stop();
	    cc.setVisible(false);
	}
	public void windowClosed(WindowEvent e) { }
	public void windowOpened(WindowEvent e) { }
	public void windowIconified(WindowEvent e) { cc.timer.stop(); }
	public void windowDeiconified(WindowEvent e) { cc.timer.start(); }
	public void windowActivated(WindowEvent e) { }
	public void windowDeactivated(WindowEvent e) { }

	public void setupMenuBar(Frame frame) {
		MenuBar menuBar = new MenuBar();

		// Controls menu
		Menu controlsMenu = new Menu("Controls");
		MenuItem startItem = new MenuItem("Start", new MenuShortcut(KeyEvent.VK_R));
		MenuItem pauseItem = new MenuItem("Pause", new MenuShortcut(KeyEvent.VK_P));
		startItem.addActionListener(e -> START.doClick());
		pauseItem.addActionListener(e -> PAUSEPLAY.doClick());
		controlsMenu.add(startItem);
		controlsMenu.add(pauseItem);

		// View menu
		Menu viewMenu = new Menu("View");
		menuTrailsItem = new CheckboxMenuItem("Show Trails", false);
		menuTrailsItem.setShortcut(new MenuShortcut(KeyEvent.VK_T));
		menuTrailsItem.addItemListener(e -> {
			if (menuTrailsItem.getState()) {
				if (TRAIL.getText().equals("Show Trails")) {
					TRAIL.doClick();
				}
			} else {
				if (TRAIL.getText().equals("Hide Trails")) {
					TRAIL.doClick();
				}
			}
		});
		viewMenu.add(menuTrailsItem);
		viewMenu.addSeparator();
		MenuItem zoomInItem = new MenuItem("Zoom In", new MenuShortcut(KeyEvent.VK_EQUALS));
		MenuItem zoomOutItem = new MenuItem("Zoom Out", new MenuShortcut(KeyEvent.VK_MINUS));
		zoomInItem.addActionListener(e -> ZOOMIN.doClick());
		zoomOutItem.addActionListener(e -> ZOOMOUT.doClick());
		viewMenu.add(zoomInItem);
		viewMenu.add(zoomOutItem);

		// Help menu
		Menu helpMenu = new Menu("Help");
		MenuItem homePageItem = new MenuItem("Prof. Vanderbei's Home Page");
		homePageItem.addActionListener(e -> {
			try {
				Desktop.getDesktop().browse(new URI("https://vanderbei.princeton.edu"));
			} catch (Exception ex) {
				ex.printStackTrace();
			}
		});
		helpMenu.add(homePageItem);

		menuBar.add(controlsMenu);
		menuBar.add(viewMenu);
		menuBar.add(helpMenu);

		frame.setMenuBar(menuBar);
	}
}
