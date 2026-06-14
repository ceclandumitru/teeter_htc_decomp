package com.htc.android.teeter;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.view.View;
import android.widget.Button;
import android.widget.TableLayout;
import android.widget.TextView;
import java.io.Closeable;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.StreamCorruptedException;
import java.util.Arrays;

public class CRankPage {
    private static final String RANK_FILENAME = "rank.list";
    private static final int RANK_MAX_COUNT = 5;
    private Activity mActivity;

    public CRankPage(Activity activity) {
        this.mActivity = activity;
    }

    public View fnCreateView() throws Throwable {
        int length;
        long[] newRankArray;
        long[] storedRankArray;
        TableLayout layout = (TableLayout) View.inflate(this.mActivity, R.layout.layout02, null);
        long[] rankArray = fnGetStoredRanks();
        if (rankArray != null && rankArray.length != 0) {
            length = rankArray.length + 1;
            newRankArray = new long[length];
            System.arraycopy(rankArray, 0, newRankArray, 0, length - 1);
        } else {
            length = 1;
            newRankArray = new long[1];
        }
        long newRank = CS.sfnGetTotalTime();
        newRankArray[length - 1] = newRank;
        Arrays.sort(newRankArray);
        int nHighlight = -1;
        int len = 5 <= length ? 5 : length;
        for (int i = 0; i < len; i++) {
            CTime t = new CTime(newRankArray[i]);
            String format = this.mActivity.getResources().getString(R.string.str_time);
            String str = String.format(format, Integer.valueOf(t.fnGetHours()), Integer.valueOf(t.fnGetMinutes()), Integer.valueOf(t.fnGetSeconds()));
            ((TextView) layout.findViewById(R.id.rank_scores1 + i)).setText(str);
            if (newRank == newRankArray[i]) {
                nHighlight = i;
            }
        }
        if (nHighlight != -1) {
            TextView rankView = (TextView) layout.findViewById(R.id.rank_scores1 + nHighlight);
            rankView.setTextColor(ColorStateList.valueOf(-16777216));
            rankView.setBackgroundColor(-1);
        }
        if (len != length) {
            storedRankArray = new long[len];
            System.arraycopy(newRankArray, 0, storedRankArray, 0, len);
        } else {
            storedRankArray = newRankArray;
        }
        fnStoreRanks(storedRankArray);
        Button newGameBtn = (Button) layout.findViewById(R.id.btn_restart);
        newGameBtn.setText(33817458);
        newGameBtn.setOnClickListener(new View.OnClickListener() { // from class: com.htc.android.teeter.CRankPage.1
            @Override // android.view.View.OnClickListener
            public void onClick(View v) {
                if (CRankPage.this.mActivity instanceof CTeeterActivity) {
                    CTeeterActivity teeterAct = (CTeeterActivity) CRankPage.this.mActivity;
                    teeterAct.fnExternalGameFlow(2);
                }
            }
        });
        Button leaveBtn = (Button) layout.findViewById(R.id.btn_quit);
        leaveBtn.setOnClickListener(new View.OnClickListener() { // from class: com.htc.android.teeter.CRankPage.2
            @Override // android.view.View.OnClickListener
            public void onClick(View v) {
                if (CRankPage.this.mActivity instanceof CTeeterActivity) {
                    CTeeterActivity teeterAct = (CTeeterActivity) CRankPage.this.mActivity;
                    teeterAct.fnExternalGameFlow(3);
                }
            }
        });
        return layout;
    }

    private boolean fnStoreRanks(long[] rankArray) throws Throwable {
        int length;
        DataOutputStream dos;
        boolean success = false;
        if (rankArray != null && (length = rankArray.length) > 0) {
            FileOutputStream fos = null;
            Closeable dos2 = null;
            success = true;
            try {
                try {
                    fos = this.mActivity.openFileOutput(RANK_FILENAME, 0);
                    dos = new DataOutputStream(fos);
                } catch (Throwable th) {
                    th = th;
                }
            } catch (FileNotFoundException e) {
                e = e;
            } catch (IOException e2) {
                e = e2;
            }
            try {
                dos.writeInt(length);
                for (long j : rankArray) {
                    dos.writeLong(j);
                }
                closeResource(dos);
                closeResource(fos);
                dos2 = dos;
            } catch (FileNotFoundException e3) {
                e = e3;
                dos2 = dos;
                e.printStackTrace();
                success = false;
                closeResource(dos2);
                closeResource(fos);
                return success;
            } catch (IOException e4) {
                e = e4;
                dos2 = dos;
                e.printStackTrace();
                success = false;
                closeResource(dos2);
                closeResource(fos);
                return success;
            } catch (Throwable th2) {
                th = th2;
                dos2 = dos;
                closeResource(dos2);
                closeResource(fos);
                throw th;
            }
        }
        return success;
    }

    private long[] fnGetStoredRanks() throws Throwable {
        DataInputStream dis;
        FileInputStream fis = null;
        Closeable dis2 = null;
        long[] rankArray = null;
        try {
            try {
                fis = this.mActivity.openFileInput(RANK_FILENAME);
                dis = new DataInputStream(fis);
            } catch (Throwable th) {
                th = th;
            }
        } catch (FileNotFoundException e) {
            e = e;
        } catch (StreamCorruptedException e2) {
            e = e2;
        } catch (IOException e3) {
            e = e3;
        }
        try {
            int length = dis.readInt();
            if (length > 0) {
                rankArray = new long[length];
                for (int i = 0; i < length; i++) {
                    rankArray[i] = dis.readLong();
                }
            }
            closeResource(dis);
            closeResource(fis);
            dis2 = dis;
        } catch (FileNotFoundException e4) {
            e = e4;
            dis2 = dis;
            e.printStackTrace();
            closeResource(dis2);
            closeResource(fis);
            return rankArray;
        } catch (StreamCorruptedException e5) {
            e = e5;
            dis2 = dis;
            e.printStackTrace();
            closeResource(dis2);
            closeResource(fis);
            return rankArray;
        } catch (IOException e6) {
            e = e6;
            dis2 = dis;
            e.printStackTrace();
            closeResource(dis2);
            closeResource(fis);
            return rankArray;
        } catch (Throwable th2) {
            th = th2;
            dis2 = dis;
            closeResource(dis2);
            closeResource(fis);
            throw th;
        }
        return rankArray;
    }

    private void closeResource(Closeable c) throws IOException {
        if (c != null) {
            try {
                c.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public void clearMemory() {
        this.mActivity = null;
    }
}
